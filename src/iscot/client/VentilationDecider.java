package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.HumiditySensorEvent;
import iscot.events.RegistrationEvent;

/**
 * Cliente Decisor de Ventilação (sem interface gráfica):
 * - Liga-se ao servidor e regista-se como DECIDER na área indicada.
 * - Ouve as leituras de humidade (HumiditySensorEvent) enviadas pelos sensores.
 * - Se a humidade ultrapassar os 60%, envia ordem para ligar o ventilador;
 *   caso contrário, envia ordem para desligar.
 */
public class VentilationDecider {

	// Limiar de humidade (%) acima do qual o ventilador deve ser ligado
	private static final double LIMIAR_HUMIDADE = 60.0;

	public static void main(String[] args) {
		// Valida os 3 argumentos exigidos: <IP> <PORTO> <AREA>
		if (args.length != 3) {
			System.err.println("Invalid arguments! Use: <IP> <PORT> <AREA>");
			return;
		}

		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			// 1. Estabelecer ligação TCP ao servidor IscoT
			System.out.println("A ligar ao servidor " + serverIP + ":" + serverPort + "...");
			Socket socket = new Socket(serverIP, serverPort);

			// 2. Criar canais de objetos (ordem inversa à do servidor)
			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			// 3. Registo inicial no servidor como DECIDER na área escolhida
			out.writeObject(new RegistrationEvent(Type.DECIDER, area));
			out.flush();

			// 4. Receber o identificador único atribuído pelo servidor
			String deviceId = (String) in.readObject();
			System.out.println("Decisor registado com sucesso! ID: " + deviceId + " | Área: " + area);
			System.out.println("À escuta de leituras de humidade...");

			// 5. Ciclo contínuo: lê valores dos sensores e publica ordens de alto nível
			while (true) {
				Object obj = in.readObject();

				if (obj instanceof HumiditySensorEvent humEvent) {
					double humidadeAtual = humEvent.getValue();
					boolean ligarVentilacao = humidadeAtual > LIMIAR_HUMIDADE;

					System.out.println("[" + deviceId + "] Humidade: " + humidadeAtual
							+ "% -> Ligar ventilador? " + ligarVentilacao);

					// Envia a ordem ao servidor, que a encaminha para o Ventilator da mesma área
					AreaVentilationOrderEvent ordem = new AreaVentilationOrderEvent(area, ligarVentilacao);
					out.writeObject(ordem);
					out.flush();
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada no Decisor: " + e.getMessage());
		}
	}
}