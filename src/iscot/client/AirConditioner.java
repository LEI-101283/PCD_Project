package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;

import javax.swing.SwingUtilities;

import iscot.client.gui.ACIcon;
import iscot.client.gui.ActuatorPanel;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaTemperatureOrderEvent;
import iscot.events.RegistrationEvent;

public class AirConditioner {

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java AirConditioner <IP> <PORT> <AREA>");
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

			out.writeObject(new RegistrationEvent(Type.ACTUATOR, area));
			out.flush();
			String deviceId = (String) in.readObject();
			System.out.println("Ar condicionado registado! ID: " + deviceId);

			ACIcon ac = new ACIcon();
			ActuatorPanel painel = new ActuatorPanel(ac);
			ClientWindow.show("AC em " + area + " [" + deviceId + "]", painel);

			LocalDateTime ultimoTimestamp = null;

			while (true) {
				Object obj = in.readObject();
				if (obj instanceof AreaTemperatureOrderEvent ordem) {
					if (ultimoTimestamp != null && ordem.getTimestamp().equals(ultimoTimestamp)) {
						continue;
					}
					ultimoTimestamp = ordem.getTimestamp();

					System.out.println("[" + deviceId + "] Ordem recebida: " + ordem);

					SwingUtilities.invokeLater(() -> {
						double tempLida = ordem.getCurrentTemperature();
						double tempMostrada = Math.max(16.0, Math.min(30.0, tempLida));
						ac.setModo(ordem.getMode());
						ac.setTemperatura(tempMostrada);
						painel.registar(ordem.toString());
					});
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada: " + e.getMessage());
		}
	}
}