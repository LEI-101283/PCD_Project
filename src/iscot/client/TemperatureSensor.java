package iscot.client;

import java.awt.BorderLayout;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;

import javax.swing.JFrame;
import javax.swing.JPanel;
import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.RegistrationEvent;
import iscot.events.TemperatureSensorEvent;
import iscot.server.Server;

public class TemperatureSensor {

	public static void main(String[] args) throws IOException {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java TemperatureSensor <IP> <PORT> <AREA>");
		} else {
			try {
			    int porto = Integer.parseInt(args[1]);
			    Areas area = Areas.valueOf(args[2]);
			    
			    Socket socket = new Socket(args[0], porto);
				// Atenção à ordem inversa em relação ao servidor para evitar deadlock!
	            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
	            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
		
			    RegistrationEvent registo = new RegistrationEvent(Type.SENSOR, area);
			
				out.writeObject(registo);
					// Símbolo 🌡️, min -10, max 50ºC, tick 5, threshold 25
				SensorControl sensorControl = new SensorControl("🌡️", "Temp - " + area, "ºC", -10, 50, 5, 25, valor -> {
						// Fase 3: Gerar evento e exibir na consola
				TemperatureSensorEvent event = new TemperatureSensorEvent(area, valor);
				out.writeObject(event);
				System.out.println("GERADO (Sensor Temp): " + event.toString());
				
				JFrame janela = new JFrame("Temperatura em " + area);
				janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

				JPanel painel = new JPanel();
				painel.setLayout(new BorderLayout());

				

				painel.add(sensorControl, BorderLayout.CENTER);
				janela.setContentPane(painel);
				janela.setLocation(700, 400);
				janela.setMinimumSize(janela.getSize());
				janela.pack();
				janela.setVisible(true);
				
			
			}catch (IOException e) {
				e.printStackTrace();	
			}
			
	    	}
	     }
}
