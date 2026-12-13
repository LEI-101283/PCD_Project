package iscot.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.Event;
import iscot.events.HighLevelOrderEvent;
import iscot.events.RegistrationEvent;
import iscot.events.SensorEvent;
import iscot.server.upgradeFilaB.EventEntry;


//  Servidor central IscoT (Message Broker):
  //- Aceita ligações TCP concorrentes de Sensores, Decisores e Atuadores.
  //- Regista cada cliente atribuindo-lhe um identificador único.
  //- Encaminha eventos através das filas de tópicos (upgradeFilaB + FilaBloqueante).
 
public class Server {

	private static final int PORT = 55000;

	// Contador partilhado entre todas as threads para gerar IDs únicos (ex: SENSOR-1, DECIDER-2)
	private static int contadorDispositivos = 0;

	// Duas filas de tópicos baseadas na tua classe upgradeFilaB (com FilaBloqueante interna)
	private static final upgradeFilaB filaSensores = new upgradeFilaB("TOPICO-SENSORES", 50);
	private static final upgradeFilaB filaOrdens = new upgradeFilaB("TOPICO-ORDENS", 50);

	/**
	 * Thread dedicada a cada cliente que se liga ao servidor.
	 */
	private class ServerListner extends Thread {

		private Socket socket;
		private ObjectInputStream in;
		private ObjectOutputStream out;

		// Dados de identificação do cliente ligado nesta socket
		private Type clientType;
		private Areas clientArea;
		private String deviceId;

		// Referência ao tópico subscrito e à thread de envio (apenas para DECIDER e ACTUATOR)
		private upgradeFilaB topicoSubscrito; //para o cliente se lembrar qual das 2 filas ^ estava a ouvir 
		private Thread senderThread;

		public ServerListner(Socket socket) throws IOException {
			this.socket = socket;
			DoConnection(socket);
		}

		
		void DoConnection(Socket socket) throws IOException {//inicia a conversa
			in = new ObjectInputStream(socket.getInputStream());
			out = new ObjectOutputStream(socket.getOutputStream());
		}

		@Override
		public void run() {
			try {
				while (true) {
					
					Object obj = in.readObject();
					// 1. Pedido de registo inicial (Secção 2.1 do enunciado)
					if (obj instanceof RegistrationEvent reg) {

						// Valida se o tipo e a área são válidos; caso contrário recusa a ligação
						if (reg.getType() == null || reg.getArea() == null) {
							System.err.println("[Servidor] Ligação recusada: Tipo ou Área inválidos.");
							break;
						}

						// Guarda a identidade do cliente na thread
						this.clientType = reg.getType();
						this.clientArea = reg.getArea();

						// Gera um ID único sincronizado e envia-o de volta ao cliente
						this.deviceId = Server.registarCliente(this);
						synchronized (out) {
							out.writeObject(this.deviceId);
							out.flush();
						}

						System.out.println("[Servidor] Cliente registado -> ID: " + this.deviceId
								+ " | Tipo: " + this.clientType + " | Área: " + this.clientArea);

						// Se o cliente for consumidor (DECIDER ou ACTUATOR), subscreve o tópico respetivo
						if (this.clientType == Type.DECIDER) {
							iniciarEnvioTopico(filaSensores);
						} else if (this.clientType == Type.ACTUATOR) { //só escuta
							iniciarEnvioTopico(filaOrdens);
						}

					// 2. Leitura enviada por um Sensor -> publica na fila para os Decisores
					} else if (obj instanceof SensorEvent sensorEvent) {
						System.out.println("[Servidor] Leitura recebida de " + deviceId + ": " + sensorEvent);
						Server.publicarEvento(sensorEvent);

					// 3. Ordem enviada por um Decisor -> publica na fila para os Atuadores
					} else if (obj instanceof HighLevelOrderEvent orderEvent) {
						System.out.println("[Servidor] Ordem recebida de " + deviceId + ": " + orderEvent);
						Server.publicarEvento(orderEvent);
					}
				}
			} catch (IOException | ClassNotFoundException e) {
				System.out.println("[Servidor] Cliente desligado (" + (deviceId != null ? deviceId : "não registado") + ").");
			} finally {
				// Limpeza de recursos quando o cliente fecha a janela ou perde ligação
				if (topicoSubscrito != null) {
					topicoSubscrito.removerSubscritor();
				}
				if (senderThread != null) {
					senderThread.interrupt();
				}
				try {
					if (in != null) in.close();
					if (out != null) out.close();
					if (socket != null && !socket.isClosed()) socket.close();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}

		/**
		 * Subscreve este cliente no tópico correspondente e lança uma thread dedicada
		 * para lhe enviar os eventos novos e confirmar a leitura no ModifiedCountdownLatch.
		 */
		private void iniciarEnvioTopico(upgradeFilaB topico) {
			this.topicoSubscrito = topico;
			EventEntry ultimoLido = topico.registarSubscritor();

			this.senderThread = new Thread(() -> {
				EventEntry cursor = ultimoLido;
				try {
					while (!socket.isClosed()) {
						// Aguarda pelo próximo evento disponível à cabeça do tópico
						cursor = topico.consumirProximo(cursor);
						try {
							// Encaminha pela rede apenas se o evento pertencer à mesma área do cliente
							if (cursor.event.getArea() == this.clientArea) {
								synchronized (out) {
									out.writeObject(cursor.event);
									out.flush();
								}
							}
						} finally {
							// Confirma SEMPRE no latch (mesmo que o evento seja de outra área)
							// para que o gestor da fila possa avançar para o evento seguinte
							cursor.latch.countdown();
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
	public static synchronized String registarCliente(ServerListner cliente) {
		contadorDispositivos++;
		return cliente.clientType + "-" + contadorDispositivos;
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
		}
	}

	public static int getPort() {
		return PORT;
	}

	/**
	 * Ponto de entrada para arrancar o servidor.
	 */
	public static void main(String[] args) {
		try {
			new Server().startServing();
		} catch (IOException e) {
			System.err.println("Erro ao iniciar o servidor: " + e.getMessage());
			e.printStackTrace();
		}
	}
}
