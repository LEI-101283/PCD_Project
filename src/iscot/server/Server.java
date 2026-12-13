package iscot.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.RegistrationEvent;
import iscot.events.SensorEvent;
import iscot.server.upgradeFilaB.EventEntry;

/**
 * Servidor central IscoT (Message Broker):
 *  - Aceita ligações TCP concorrentes de Sensores, Decisores e Atuadores.
 *  - Regista cada cliente atribuindo-lhe um identificador único.
 *  - Encaminha eventos através das filas de tópicos (upgradeFilaB + FilaBloqueante).
 */
public class Server {

	private static final int PORT = 55000;

	// CORREÇÃO (#2): contador atómico em vez de synchronized num método estático
	private static final AtomicInteger contadorDispositivos = new AtomicInteger(0);

	private static final upgradeFilaB filaSensores = new upgradeFilaB("TOPICO-SENSORES", 50);
	private static final upgradeFilaB filaOrdens = new upgradeFilaB("TOPICO-ORDENS", 50);

	/**
	 * CORREÇÃO (#1): classe estática — não precisa de referência à Server.
	 * Thread dedicada a cada cliente que se liga ao servidor.
	 */
	private static class ServerListner extends Thread {

		private final Socket socket;
		private ObjectInputStream in;
		private ObjectOutputStream out;

		private Type clientType;
		private Areas clientArea;
		private String deviceId;

		private upgradeFilaB topicoSubscrito;
		private Thread senderThread;

		// CORREÇÃO (#9): evitar re-registo do mesmo cliente
		private boolean registado = false;

		public ServerListner(Socket socket) throws IOException {
			this.socket = socket;
			DoConnection(socket);
		}

		void DoConnection(Socket socket) throws IOException {
			// Ordem importante: criar ObjectOutputStream primeiro faz flush do header
			// e evita deadlock com o InputStream do outro lado.
			out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			in = new ObjectInputStream(socket.getInputStream());
		}

		@Override
		public void run() {
			try {
				while (!socket.isClosed()) {

					Object obj = in.readObject();

					// 1. Pedido de registo inicial (Secção 2.1)
					if (obj instanceof RegistrationEvent reg) {

						// CORREÇÃO (#9): recusar segundo registo
						if (registado) {
							System.err.println("[Servidor] Cliente já registado. Ignorado.");
							continue;
						}

						if (reg.getType() == null || reg.getArea() == null) {
							System.err.println("[Servidor] Ligação recusada: Tipo ou Área inválidos.");
							break;
						}

						this.clientType = reg.getType();
						this.clientArea = reg.getArea();
						this.deviceId = Server.registarCliente(this);
						this.registado = true;

						synchronized (out) {
							out.writeObject(this.deviceId);
							out.flush();
						}

						System.out.println("[Servidor] Cliente registado -> ID: " + this.deviceId
								+ " | Tipo: " + this.clientType + " | Área: " + this.clientArea);

						// Subscrição conforme o tipo
						if (this.clientType == Type.DECIDER) {
							iniciarEnvioTopico(filaSensores);
						} else if (this.clientType == Type.ACTUATOR) {
							iniciarEnvioTopico(filaOrdens);
						}

					// 2. Leitura de um Sensor -> publica para os Decisores
					} else if (obj instanceof SensorEvent sensorEvent) {
						System.out.println("[Servidor] Leitura recebida de " + deviceId + ": " + sensorEvent);
						Server.publicarEvento(sensorEvent);

					// 3. Ordem de um Decisor -> publica para os Atuadores
					} else if (obj instanceof HighLevelOrderEvent orderEvent) {
						System.out.println("[Servidor] Ordem recebida de " + deviceId + ": " + orderEvent);
						Server.publicarEvento(orderEvent);
					}
				}
			} catch (IOException | ClassNotFoundException e) {
				System.out.println("[Servidor] Cliente desligado ("
						+ (deviceId != null ? deviceId : "não registado") + ").");
			} finally {
				// Remover subscrição ANTES de fechar (o gestor deixa de esperar por este cliente)
				if (topicoSubscrito != null) {
					topicoSubscrito.removerSubscritor();
				}
				if (senderThread != null) {
					senderThread.interrupt();
				}
				try {
					if (in != null) in.close();
					if (out != null) out.close();
					if (!socket.isClosed()) socket.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}

		/**
		 * Subscreve este cliente no tópico e lança uma thread dedicada para lhe enviar
		 * eventos novos, confirmando sempre o consumo no latch.
		 */
		private void iniciarEnvioTopico(upgradeFilaB topico) {
			this.topicoSubscrito = topico;
			EventEntry ultimoLido = topico.registarSubscritor();

			this.senderThread = new Thread(() -> {
				EventEntry cursor = ultimoLido;
				try {
					while (!socket.isClosed()) {
						EventEntry novo = topico.consumirProximo(cursor);
						if (novo == null) {
							break; // shutdown do tópico
						}
						cursor = novo;
						try {
							if (cursor.event.getArea() == this.clientArea) {
								synchronized (out) {
									out.writeObject(cursor.event);
									out.flush();
								}
							}
						} finally {
							// Confirma SEMPRE no latch (mesmo que a área não bata)
							// para que o gestor da fila possa avançar
							if (cursor.latch != null) {
								cursor.latch.countdown();
							}
						}
					}
				} catch (InterruptedException | IOException e) {
					// Termina silenciosamente quando o cliente se desliga
				}
			});
			this.senderThread.setDaemon(true);
			this.senderThread.start();
		}
	}

	/**
	 * Gera um identificador único para cada cliente registado (Secção 2.1).
	 */
	public static String registarCliente(ServerListner cliente) {
		int n = contadorDispositivos.incrementAndGet();
		return cliente.clientType + "-" + n;
	}

	/**
	 * Encaminha o evento recebido para a fila de tópico correspondente.
	 */
	public static void publicarEvento(Event evento) {
		if (evento instanceof SensorEvent) {
			filaSensores.publicar(evento);
		} else if (evento instanceof HighLevelOrderEvent) {
			filaOrdens.publicar(evento);
		}
	}

	/**
	 * Abre o porto TCP e aceita ligações de clientes continuamente.
	 */
	public void startServing() throws IOException {
		ServerSocket ss = new ServerSocket(PORT);
		System.out.println("Servidor IscoT à escuta no porto " + PORT + "...");
		try {
			while (true) {
				Socket socket = ss.accept();
				new ServerListner(socket).start();
			}
		} finally {
			ss.close();
			filaSensores.shutdown();
			filaOrdens.shutdown();
		}
	}

	public static int getPort() {
		return PORT;
	}

	public static void main(String[] args) {
		try {
			new Server().startServing();
		} catch (IOException e) {
			System.err.println("Erro ao iniciar o servidor: " + e.getMessage());
			e.printStackTrace();
		}
	}
}