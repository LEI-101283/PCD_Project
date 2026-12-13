package iscot.events;

import iscot.enums.Areas;

public class AreaIrrigationOrderEvent extends HighLevelOrderEvent {
	private final boolean turnOnWater;
	private final double currentMoisture;

	public AreaIrrigationOrderEvent(Areas area, boolean turnOnWater, double currentMoisture) {
		super(area);
		this.turnOnWater = turnOnWater;
		this.currentMoisture = currentMoisture;
	}

	public boolean isTurnOnWater() {
		return turnOnWater;
	}

	public double getCurrentMoisture() {
		return currentMoisture;
	}

	@Override
	public String toString() {
		return "Rega " + (turnOnWater ? "LIGADA" : "DESLIGADA") + " (solo a " + currentMoisture + "%)";
	}
}