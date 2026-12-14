package iscot.client.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import javax.swing.Timer;

public class VentilatorIcon extends ComponentState {
    
    private double angulo = 0;
    private Timer timerAnimacao;

    public VentilatorIcon() {
        // Cria o temporizador para animar a rotação (30ms = rotação suave)
        timerAnimacao = new Timer(30, e -> {
            if (isAtivo()) {
                angulo += 6; // Velocidade da rotação (aumenta para rodar mais rápido)
                if (angulo >= 360) angulo = 0;
                repaint(); // Pede à GUI para redesenhar
            }
        });
        timerAnimacao.start();
    }

    public void setLigado(boolean ligado) {
        setAtivo(ligado);
    }

    public boolean isLigado() {
        return isAtivo();
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        // Limpa o fundo para não deixar rasto da rotação
        g.setColor(getBackground());
        g.fillRect(0, 0, getWidth(), getHeight());

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        g2.setColor(corEstado());

        // Guarda o estado original
        AffineTransform original = g2.getTransform();

        // Se estiver ativo, roda as lâminas
        if (isAtivo()) {
            g2.rotate(Math.toRadians(angulo), cx, cy);
        }

        // Desenha as 3 lâminas (baseado no teu código antigo)
        for (int i = 0; i < 3; i++) {
            Graphics2D folha = (Graphics2D) g2.create();
            folha.rotate(Math.toRadians(i * 120), cx, cy);

            Path2D forma = new Path2D.Double();
            forma.moveTo(cx, cy - 5);
            forma.curveTo(
                cx - 8, cy - 18,
                cx - 12, cy - 35,
                cx, cy - 39
            );
            forma.curveTo(
                cx + 12, cy - 35,
                cx + 8, cy - 18,
                cx, cy - 5
            );
            forma.closePath();
            folha.fill(forma);
            folha.dispose();
        }

        // Restaura a rotação para desenhar o centro direitinho
        g2.setTransform(original);

        // Desenha o centro do ventilador
        g2.setColor(Color.GRAY);
        g2.fillOval(cx - 9, cy - 9, 18, 18);

        g2.dispose();
    }
}