package iscot.client;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import javax.swing.JFrame;
import javax.swing.JPanel;

import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.GroundMoistureSensorEvent;
import iscot.events.RegistrationEvent;

public class GroundMoistureSensor {

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java GroundMoistureSensor <IP> <PORT> <AREA>");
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

			out.writeObject(new RegistrationEvent(Type.SENSOR, area));
			out.flush();
			String deviceId = (String) in.readObject();
			System.out.println("Sensor de solo registado! ID: " + deviceId);

			JFrame janela = new JFrame("Solo em " + area + " [" + deviceId + "]");
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
			janela.addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosing(WindowEvent e) {
					try { socket.close(); } catch (IOException ignored) {}
				}
			});

			JPanel painel = new JPanel(new BorderLayout());
			
			// Slider de 0 a 100, tick visual de 20, precisão 1, começa a 50
			SensorControl sensorControl = new SensorControl("🌱", "Solo - " + area, "%",
					0, 100, 20, 1, 50, valor -> {
						GroundMoistureSensorEvent event = new GroundMoistureSensorEvent(area, valor);
						try {
							out.writeObject(event);
							out.flush();
						} catch (IOException ex) {
							System.err.println("Erro a enviar evento: " + ex.getMessage());
						}
						System.out.println("GERADO (Sensor Solo): " + event);
					});

			painel.add(sensorControl, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.setLocation(750, 400);
			janela.pack();
			janela.setMinimumSize(janela.getSize());
			janela.setVisible(true);

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Erro na ligação ao servidor: " + e.getMessage());
			e.printStackTrace();
		}
	}
}