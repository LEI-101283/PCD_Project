package iscot.client;

import java.awt.BorderLayout;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import javax.swing.JFrame;
import javax.swing.JPanel;

import iscot.client.gui.VentilatorIcon;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.AreaVentilationOrderEvent;
import iscot.events.RegistrationEvent;

/**
 * Cliente Atuador Ventilador:
 * - Liga-se ao servidor e regista-se como ACTUATOR na área indicada.
 * - Fica à escuta de ordens de ventilação vindas do Decisor e atualiza a GUI.
 */
public class Ventilator {

	public static void main(String[] args) {
		// Valida os 3 argumentos exigidos: <IP> <PORTO> <AREA>
		if (args.length != 3) {
			System.err.println("Invalid arguments! Use: <IP> <PORT> <AREA>");
			return;
		}

		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			// 1. Estabelecer ligação TCP ao servidor
			System.out.println("A ligar ao servidor " + serverIP + ":" + serverPort + "...");
			Socket socket = new Socket(serverIP, serverPort);

			// 2. Criar canais de objetos (ordem inversa à do servidor)
			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			// 3. Registo inicial no servidor como ACTUATOR
			RegistrationEvent registo = new RegistrationEvent(Type.ACTUATOR, area);
			out.writeObject(registo);
			out.flush();

			// 4. Receber o identificador único atribuído pelo servidor
			String deviceId = (String) in.readObject();
			System.out.println("Atuador registado com sucesso! ID atribuído: " + deviceId);

			// 5. Abrir a interface gráfica (GUI)
			JFrame janela = new JFrame("Ventilador [" + deviceId + "] em " + area);
			janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

			JPanel painel = new JPanel(new BorderLayout());
			VentilatorIcon ventilator = new VentilatorIcon();
			painel.add(ventilator, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.setLocation(850, 400);
			janela.pack();
			janela.setVisible(true);

			// 6. Substitui os antigos TODOs: ciclo contínuo à escuta de ordens reais do servidor
			while (true) {
				Object obj = in.readObject();

				if (obj instanceof AreaVentilationOrderEvent ordem) {
					System.out.println("[" + deviceId + "] Ordem recebida: " + ordem);
					ventilator.setAtivo(ordem.isOn());
				}
			}

		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Ligação ao servidor terminada: " + e.getMessage());
		}
	}
}