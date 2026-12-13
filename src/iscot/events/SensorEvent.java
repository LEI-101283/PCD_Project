package iscot.events;

import iscot.enums.Areas;
import iscot.enums.Type;

public abstract class SensorEvent extends Event {
	
	private static final long serialVersionUID = 1L;
	private final double value;

	protected SensorEvent(Areas area, double value) {
		super(Type.SENSOR, area); // Força sempre o tópico SENSOR
		this.value = value;
	}

	public double getValue() {
		return value;
	}

}
