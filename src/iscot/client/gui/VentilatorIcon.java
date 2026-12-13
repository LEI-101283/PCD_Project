package iscot.client.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Timer;

public class VentilatorIcon extends ComponentState {

    private double angulo = 0;
    private Timer timerAnimacao;

    public VentilatorIcon() {
        // Timer que corre a cada 50 milissegundos (20 frames por segundo)
        timerAnimacao = new Timer(50, e -> {
            // Se o ventilador estiver ligado, avança o ângulo
            if (isAtivo()) {
                angulo += 10; // Velocidade da rotação
                if (angulo >= 360) angulo = 0;
                repaint(); // Desenha de novo
            }
        });
        timerAnimacao.start(); // Inicia o timer
    }

    @Override
    protected void paintComponent(Graphics g) {
        // Em vez de super.paintComponent(g), limpamos o fundo manualmente:
        g.setColor(getBackground());
        g.fillRect(0, 0, getWidth(), getHeight());
        
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;
        int raio = 30; // Tamanho das lâminas

        if (!isAtivo()) {
            // Desligado: desenha o ícone estático (cinzento)
            g2.setColor(corEstado());
        } else {
            // Ligado: desenha a verde (ou azul, à escolha)
            g2.setColor(new Color(40, 180, 80)); 
        }

        g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Desenha 3 lâminas do ventilador rotativas
        for (int i = 0; i < 3; i++) {
            // Calcula o ângulo de cada lâmina (120º de diferença + o ângulo atual da animação)
            double anguloLamina = Math.toRadians((i * 120) + angulo);
            
            // Calcula a ponta da lâmina
            int x = (int) (cx + raio * Math.cos(anguloLamina));
            int y = (int) (cy + raio * Math.sin(anguloLamina));
            
            // Desenha a linha do centro até à ponta
            g2.drawLine(cx, cy, x, y);
            
            // Opcional: desenhar um pequeno círculo na ponta para parecer mais real
            g2.fillOval(x - 5, y - 5, 10, 10);
        }

        g2.dispose();
    }
}