package iscot.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;

import javax.swing.SwingUtilities;

import iscot.client.gui.ActuatorPanel;
import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.RegistrationEvent;

public class Ventilator {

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

			out.writeObject(new RegistrationEvent(Type.ACTUATOR, area));
			out.flush();
			String deviceId = (String) in.readObject();
			System.out.println("Atuador registado! ID: " + deviceId);

			VentilatorIcon ventilator = new VentilatorIcon();
			ActuatorPanel painel = new ActuatorPanel(ventilator);
			ClientWindow.show("Ventilador [" + deviceId + "] em " + area, painel);

			LocalDateTime ultimoTimestamp = null; // Filtro de duplicados

			while (true) {
				Object obj = in.readObject();
				if (obj instanceof AreaVentilationOrderEvent ordem) {
					// Se for o mesmo evento que já processámos, ignora
					if (ultimoTimestamp != null && ordem.getTimestamp().equals(ultimoTimestamp)) {
						continue;
					}
					ultimoTimestamp = ordem.getTimestamp();

					System.out.println("[" + deviceId + "] Ordem recebida: " + ordem);
					
					SwingUtilities.invokeLater(() -> {
						ventilator.setAtivo(ordem.isOn());
						painel.registar(ordem.toString());
					});
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada: " + e.getMessage());
		}
	}
}