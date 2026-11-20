package iscot.client;

import java.awt.BorderLayout;
import javax.swing.JFrame;
import javax.swing.JPanel;
import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.events.LightSensorEvent;

public class LightSensor {

	public static void main(String[] args) {
		if (args.length != 3) {
			System.err.println("Invalid arguments! Usage: java LightSensor <IP> <PORT> <AREA>");
		} else {
			// TODO connect to the server
			// TODO register with the server
			Areas area = Areas.valueOf(args[2]);

			JFrame janela = new JFrame("Luminosidade em " + area);
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

			JPanel painel = new JPanel();
			painel.setLayout(new BorderLayout());

			// Símbolo 💡, Título, Unidade %, min 0, max 100, tick 10, threshold 30
			SensorControl sensorControl = new SensorControl("💡", "Luz - " + area, "%", 0, 100, 10, 30, valor -> {
				// Fase 3: Gerar evento e exibir na consola
				LightSensorEvent event = new LightSensorEvent(area, valor);
				System.out.println("GERADO (Sensor Luz): " + event.toString());
			});

			painel.add(sensorControl, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.setLocation(650, 400); // Posição ligeiramente ao lado para não sobrepor janelas
			janela.setMinimumSize(janela.getSize());
			janela.pack();
			janela.setVisible(true);
		}
	}

}
