package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.LightSensorEvent;
import iscot.events.RegistrationEvent;

public class LightDecider {

	private static final double LIMIAR_ESCURO = 30.0;

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Use: <IP> <PORT> <AREA>");
			return;
		}

		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			Socket socket = new Socket(serverIP, serverPort);
			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			out.writeObject(new RegistrationEvent(Type.DECIDER, area));
			out.flush();

			String deviceId = (String) in.readObject();
			System.out.println("Decisor de Luz registado! ID: " + deviceId + " | Área: " + area);

			while (true) {
				Object obj = in.readObject();

				if (obj instanceof LightSensorEvent luzEvent) {
					double luz = luzEvent.getValue();
					boolean ligarLuz = luz < LIMIAR_ESCURO;

					System.out.println("[" + deviceId + "] Luz: " + luz + "% -> Ligar? " + ligarLuz);

					out.writeObject(new AreaLightingOrderEvent(area, ligarLuz, luz));
					out.flush();
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada no Decisor: " + e.getMessage());
		}
	}
}
