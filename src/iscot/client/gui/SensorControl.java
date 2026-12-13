package iscot.client.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.function.DoubleConsumer;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingConstants;

public class SensorControl extends JPanel {

	private final JSlider slider;
	private final JLabel valorLabel;
	private final double divisor;
	private final DoubleConsumer onChange;

	public SensorControl(String simbolo, String titulo, String unidade, int min, int max, int tick, int threshold,
			DoubleConsumer onChange) {
		this(simbolo, titulo, unidade, min, max, tick, 1, threshold, onChange);
	}

	public SensorControl(String simbolo, String titulo, String unidade, int min, int max, int tick, int minorTick,
			int threshold, DoubleConsumer onChange) {
		setLayout(new BorderLayout());

		this.onChange = onChange;
		this.divisor = 1.0; 

		JLabel topo = new JLabel(simbolo + " " + titulo, SwingConstants.CENTER);
		add(topo, BorderLayout.NORTH);

		// O valor inicial é o 'threshold' (no teu caso, 24)
		slider = new JSlider(JSlider.HORIZONTAL, min, max, threshold);
		slider.setMajorTickSpacing(tick);
		slider.setMinorTickSpacing(minorTick); 
		slider.setPaintTicks(true);
		slider.setPaintLabels(true);
		slider.setSnapToTicks(false); 

		add(slider, BorderLayout.CENTER);

		JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER));
		
		// O texto inicial mostra o threshold
		valorLabel = new JLabel(String.format("Valor: %d %s", threshold, unidade));
		bottom.add(valorLabel);
		add(bottom, BorderLayout.SOUTH);

		slider.addChangeListener(e -> {
			if (!slider.getValueIsAdjusting()) {
				double valor = slider.getValue() / divisor;
				valorLabel.setText(String.format("Valor: %.0f %s", valor, unidade));
				if (onChange != null) {
					onChange.accept(valor);
				}
			}
		});
	}

	public JSlider getSlider() {
		return slider;
	}
}