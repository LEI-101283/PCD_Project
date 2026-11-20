package iscot.client;

import java.awt.BorderLayout;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import javax.swing.JFrame;
import javax.swing.JPanel;
import iscot.client.gui.LightIcon;
import iscot.client.gui.SensorControl;
import iscot.enums.Areas;
import iscot.enums.Type;
import iscot.events.HumiditySensorEvent;
import iscot.events.RegistrationEvent;

public class HumiditySensor {

	/**
	 * 
	 * @param server    address and port
	 * @param roomName: string
	 * @throws IOException
	 * @throws UnknownHostException
	 * @throws NumberFormatException
	 * @throws InterruptedException
	 */
	public static void main(String[] args) throws NumberFormatException, InterruptedException {
		if (args.length != 3) {
			System.err.println("Invalid arguments!");
		} 
		String serverIP = args[0];
		int serverPort = Integer.parseInt(args[1]);
		Areas area = Areas.valueOf(args[2]);

		try {
			// 1. ESTABELECER LIGAÇÃO TCP AO SERVIDOR
			System.out.println("A ligar ao servidor " + serverIP + ":" + serverPort + "...");
			Socket socket = new Socket(serverIP, serverPort);

			// 2. CRIAR CANAIS DE OBJETOS (Ordem inversa à do servidor!)
			// O cliente cria o ObjectOutputStream primeiro e faz flush() para enviar o cabeçalho
			ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

			// 3. REGISTO INICIAL NO SERVIDOR (Secção 2.1 do enunciado)
			// Envia o seu Tipo (SENSOR) e a Área onde está instalado
			RegistrationEvent registo = new RegistrationEvent(Type.SENSOR, area);
			out.writeObject(registo);
			out.flush();

			// 4. RECEBER CONFIRMAÇÃO E ID ÚNICO GERADO PELO SERVIDOR
			String deviceId = (String) in.readObject();
			System.out.println("Registado com sucesso! ID atribuído pelo servidor: " + deviceId);
			// TODO connect to the server

			// TODO register with the server
		

			JFrame janela = new JFrame("Humidade em " + area);
			janela.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

			// Criar os componentes gráficos
			JPanel painel = new JPanel();
			painel.setLayout(new BorderLayout());
			SensorControl sensorControl = new SensorControl("☀", "Humidade - " + area, "%", 0, 100, 11, 50, valor -> {
				// 1. Criar o evento correspondente à leitura deste sensor
				HumiditySensorEvent event = new HumiditySensorEvent(area, valor);
				try {
				out.writeObject(event);
				out.flush();
				}catch (IOException e) {
					System.out.print(e.getMessage() );
				}

				// 2. Exibir o evento na consola (Fase 3 do enunciado)
				System.out.println("GERADO (Sensor Humidade): " + event.toString());
			});
			painel.add(sensorControl, BorderLayout.CENTER);
			janela.setContentPane(painel);
			janela.setLocation(600, 400);
			janela.setMinimumSize(janela.getSize());
			janela.pack();
			janela.setVisible(true);
		} catch (IOException | ClassNotFoundException e) {
			System.err.println("Erro na ligação ao servidor: " + e.getMessage());
			e.printStackTrace();
		}
	}
}


