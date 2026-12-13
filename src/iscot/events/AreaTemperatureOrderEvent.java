package iscot.events;

import iscot.enums.AirConditioningMode;
import iscot.enums.Areas;

public class AreaTemperatureOrderEvent extends HighLevelOrderEvent {
	private final double currentTemperature;
	private final AirConditioningMode mode;

	public AreaTemperatureOrderEvent(Areas area, double currentTemperature, AirConditioningMode mode) {
		super(area);
		this.currentTemperature = currentTemperature;
		this.mode = mode;
	}

	public double getCurrentTemperature() {
		return currentTemperature;
	}

	public AirConditioningMode getMode() {
		return mode;
	}

	@Override
	public String toString() {
		return "AC " + mode + " (lido " + currentTemperature + "ºC)";
	}
}