package com.espe.girocontrol.domain.model;

public class TriggerResult {

    private final boolean triggered;
    private final AxisType axis;
    private final float peakValue;
    private final EngineState state;

    public TriggerResult(boolean triggered, AxisType axis, float peakValue, EngineState state) {
        this.triggered = triggered;
        this.axis = axis;
        this.peakValue = peakValue;
        this.state = state;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public AxisType getAxis() {
        return axis;
    }

    public float getPeakValue() {
        return peakValue;
    }

    public EngineState getState() {
        return state;
    }
}
