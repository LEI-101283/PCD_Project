package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;

import javax.swing.SwingUtilities;

import iscot.client.gui.ActuatorPanel;
import iscot.client.gui.LightIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaLightingOrderEvent;
import iscot.events.RegistrationEvent;

public class LightActuator {

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java LightActuator <IP> <PORT> <AREA>");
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
			System.out.println("Atuador de luz registado! ID: " + deviceId);

			LightIcon luz = new LightIcon();
			ActuatorPanel painel = new ActuatorPanel(luz);
			ClientWindow.show("Luz em " + area + " [" + deviceId + "]", painel);

			LocalDateTime ultimoTimestamp = null;

			while (true) {
				Object obj = in.readObject();
				if (obj instanceof AreaLightingOrderEvent ordem) {
					if (ultimoTimestamp != null && ordem.getTimestamp().equals(ultimoTimestamp)) {
						continue;
					}
					ultimoTimestamp = ordem.getTimestamp();

					System.out.println("[" + deviceId + "] Ordem recebida: " + ordem);

					SwingUtilities.invokeLater(() -> {
						luz.setLigada(ordem.isTurnOnLights());
						painel.registar(ordem.toString());
					});
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada: " + e.getMessage());
		}
	}
}