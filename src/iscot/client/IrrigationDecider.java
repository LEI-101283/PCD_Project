package iscot.events;

import iscot.enums.Areas;

public class AreaLightingOrderEvent extends HighLevelOrderEvent {
	private final boolean turnOnLights;
	private final double currentLight;

	public AreaLightingOrderEvent(Areas area, boolean turnOnLights, double currentLight) {
		super(area);
		this.turnOnLights = turnOnLights;
		this.currentLight = currentLight;
	}

	public boolean isTurnOnLights() {
		return turnOnLights;
	}

	public double getCurrentLight() {
		return currentLight;
	}

	@Override
	public String toString() {
		return "Luz " + (turnOnLights ? "LIGADA" : "DESLIGADA") + " (lido " + currentLight + "%)";
	}
}
