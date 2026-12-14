package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.RegistrationEvent;
import iscot.events.TemperatureSensorEvent;

public class TemperatureDecider {

	private static final double LIMIAR_FRIO = 21.0;
	private static final double LIMIAR_QUENTE = 26.0;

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
			System.out.println("Decisor registado com sucesso! ID: " + deviceId + " | Área: " + area);
			System.out.println("À escuta de leituras de temperatura...");

			while (true) {
				Object obj = in.readObject();

				if (obj instanceof TemperatureSensorEvent tempEvent) {
					double temp = tempEvent.getValue();

					if (temp < LIMIAR_FRIO) {
						System.out.println("[" + deviceId + "] Temp: " + temp + "ºC -> AQUECER");
						out.writeObject(new AreaTemperatureOrderEvent(area, temp, AirConditioningMode.Aquecimento));
						out.flush();
						
					} else if (temp > LIMIAR_QUENTE) {
						System.out.println("[" + deviceId + "] Temp: " + temp + "ºC -> ARREFECER");
						out.writeObject(new AreaTemperatureOrderEvent(area, temp, AirConditioningMode.Frio));
						out.flush();
						
					} else {
						// Entre 21 e 26 -> Desligar
						System.out.println("[" + deviceId + "] Temp: " + temp + "ºC -> CONFORTO (DESLIGAR)");
						out.writeObject(new AreaTemperatureOrderEvent(area, temp, AirConditioningMode.Desligado));
						out.flush();
					}
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada no Decisor: " + e.getMessage());
		}
	}
}
