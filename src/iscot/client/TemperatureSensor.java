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
import iscot.events.RegistrationEvent;
import iscot.events.TemperatureSensorEvent;

public class TemperatureSensor {

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java TemperatureSensor <IP> <PORT> <AREA>");
			return;
		}

		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			System.out.println("A ligar ao servidor " + serverIP + ":" + serverPort + "...");
			Socket socket = new Socket(serverIP, serverPort);

			// Ordem inversa à do servidor (evita deadlock)
			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			// Registo
			out.writeObject(new RegistrationEvent(Type.SENSOR, area));
			out.flush();
			String deviceId = (String) in.readObject();
			System.out.println("Sensor de temperatura registado! ID: " + deviceId);

			// GUI criada UMA vez, fora do callback
			JFrame janela = new JFrame("Temperatura em " + area + " [" + deviceId + "]");
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
			janela.addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosing(WindowEvent e) {
					try { socket.close(); } catch (IOException ignored) {}
				}
			});

			JPanel painel = new JPanel(new BorderLayout());
			
			// Slider de 16 a 30, tick visual de 5, mas precisão (minor) de 1 em 1
			SensorControl sensorControl = new SensorControl("🌡️", "Temp - " + area, "ºC",
					16, 30, 5, 1, 24, valor -> {
						TemperatureSensorEvent event = new TemperatureSensorEvent(area, valor);
						try {
							out.writeObject(event);
							out.flush();
						} catch (IOException ex) {
							System.err.println("Erro a enviar evento: " + ex.getMessage());
						}
						System.out.println("GERADO (Sensor Temp): " + event);
					});

			painel.add(sensorControl, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.setLocation(700, 400);
			janela.pack();
			janela.setMinimumSize(janela.getSize());
			janela.setVisible(true);

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Erro na ligação ao servidor: " + e.getMessage());
			e.printStackTrace();
		}
	}
}