package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaIrrigationOrderEvent;
import iscot.events.GroundMoistureSensorEvent;
import iscot.events.RegistrationEvent;

/**
 * Decisor de Rega:
 * - Ouve as leituras do solo (GroundMoistureSensorEvent).
 * - Se a humidade do solo < 40%, liga a rega.
 * - Se a humidade do solo >= 40%, desliga a rega.
 */
public class IrrigationDecider {

	private static final double LIMIAR_SECO = 40.0;

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Use: <IP> <PORT> <AREA>");
			return;
		}

		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			System.out.println("A ligar ao servidor " + serverIP + ":" + serverPort + "...");
			Socket socket = new Socket(serverIP, serverPort);

			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			out.writeObject(new RegistrationEvent(Type.DECIDER, area));
			out.flush();

			String deviceId = (String) in.readObject();
			System.out.println("Decisor de Rega registado! ID: " + deviceId + " | Área: " + area);
			System.out.println("À escuta de leituras do solo...");

			while (true) {
				Object obj = in.readObject();

				if (obj instanceof GroundMoistureSensorEvent soloEvent) {
					double humidadeSolo = soloEvent.getValue();
					boolean ligarRega = humidadeSolo < LIMIAR_SECO;

					System.out.println("[" + deviceId + "] Solo: " + humidadeSolo + "% -> Ligar rega? " + ligarRega);

					// Envia a ordem para o atuador, incluindo a humidade atual
					out.writeObject(new AreaIrrigationOrderEvent(area, ligarRega, humidadeSolo));
					out.flush();
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada no Decisor: " + e.getMessage());
		}
	}
}
