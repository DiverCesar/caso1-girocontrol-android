package com.espe.girocontrol.domain.usecase;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.domain.model.AxisType;
import com.espe.girocontrol.domain.model.EngineState;
import com.espe.girocontrol.domain.model.GyroReading;
import com.espe.girocontrol.domain.model.TriggerResult;

/**
 * Motor puro de reglas de negocio para disparo por giroscopio con histéresis.
 * Máquina de estados: READY -> LOCKED_COOLDOWN (espera estabilidad) -> READY.
 */
public class GyroTriggerEngine {

    private boolean sensorAvailable;
    private boolean monitoringEnabled;
    private float activationThresholdRadS;
    private final float stabilityThresholdRadS;
    private final long stabilityWindowMs;
    private EngineState currentState;
    private long stabilityStartTimestampMs = -1L;

    public GyroTriggerEngine(boolean sensorAvailable) {
        this(
                sensorAvailable,
                Constants.DEFAULT_THRESHOLD_RAD_S,
                Constants.STABILITY_THRESHOLD_RAD_S,
                Constants.STABILITY_WINDOW_MS
        );
    }

    public GyroTriggerEngine(
            boolean sensorAvailable,
            float activationThresholdRadS,
            float stabilityThresholdRadS,
            long stabilityWindowMs
    ) {
        this.sensorAvailable = sensorAvailable;
        this.activationThresholdRadS = activationThresholdRadS;
        this.stabilityThresholdRadS = stabilityThresholdRadS;
        this.stabilityWindowMs = stabilityWindowMs;
        this.monitoringEnabled = sensorAvailable;
        this.currentState = sensorAvailable ? EngineState.READY : EngineState.SENSOR_MISSING;
    }

    public synchronized void setSensorAvailable(boolean available) {
        this.sensorAvailable = available;
        this.stabilityStartTimestampMs = -1L;
        if (!available) {
            this.monitoringEnabled = false;
            this.currentState = EngineState.SENSOR_MISSING;
        } else if (this.currentState == EngineState.SENSOR_MISSING) {
            this.currentState = this.monitoringEnabled ? EngineState.READY : EngineState.PAUSED;
        }
    }

    public synchronized void setMonitoringEnabled(boolean enabled) {
        if (!sensorAvailable) {
            this.monitoringEnabled = false;
            this.currentState = EngineState.SENSOR_MISSING;
            return;
        }
        this.monitoringEnabled = enabled;
        this.stabilityStartTimestampMs = -1L;
        this.currentState = enabled ? EngineState.READY : EngineState.PAUSED;
    }

    public synchronized boolean isMonitoringEnabled() {
        return monitoringEnabled && sensorAvailable;
    }

    public synchronized void setActivationThresholdRadS(float thresholdRadS) {
        if (thresholdRadS > stabilityThresholdRadS) {
            this.activationThresholdRadS = thresholdRadS;
        }
    }

    public synchronized float getActivationThresholdRadS() {
        return activationThresholdRadS;
    }

    public float getStabilityThresholdRadS() {
        return stabilityThresholdRadS;
    }

    public long getStabilityWindowMs() {
        return stabilityWindowMs;
    }

    public synchronized EngineState getCurrentState() {
        return currentState;
    }

    public synchronized void reset() {
        this.stabilityStartTimestampMs = -1L;
        if (!sensorAvailable) {
            this.currentState = EngineState.SENSOR_MISSING;
        } else {
            this.currentState = monitoringEnabled ? EngineState.READY : EngineState.PAUSED;
        }
    }

    public synchronized TriggerResult processReading(GyroReading reading) {
        if (!sensorAvailable) {
            currentState = EngineState.SENSOR_MISSING;
            return new TriggerResult(false, AxisType.NONE, 0f, currentState);
        }
        if (reading == null) {
            return new TriggerResult(false, AxisType.NONE, 0f, currentState);
        }
        if (!monitoringEnabled) {
            currentState = EngineState.PAUSED;
            stabilityStartTimestampMs = -1L;
            return new TriggerResult(false, AxisType.NONE, 0f, currentState);
        }

        float absX = Math.abs(reading.getX());
        float absY = Math.abs(reading.getY());
        float absZ = Math.abs(reading.getZ());

        if (currentState == EngineState.LOCKED_COOLDOWN) {
            boolean allAxesStable = absX < stabilityThresholdRadS
                    && absY < stabilityThresholdRadS
                    && absZ < stabilityThresholdRadS;
            if (allAxesStable) {
                if (stabilityStartTimestampMs < 0L) {
                    stabilityStartTimestampMs = reading.getTimestampMs();
                } else {
                    long stableDuration = reading.getTimestampMs() - stabilityStartTimestampMs;
                    if (stableDuration >= stabilityWindowMs) {
                        currentState = EngineState.READY;
                        stabilityStartTimestampMs = -1L;
                    }
                }
            } else {
                stabilityStartTimestampMs = -1L;
            }
            float currentMax = Math.max(absX, Math.max(absY, absZ));
            return new TriggerResult(false, AxisType.NONE, currentMax, currentState);
        }

        AxisType predominantAxis = resolvePredominantAxis(absX, absY, absZ);
        float peak = getAxisMagnitude(predominantAxis, absX, absY, absZ);

        if (peak >= activationThresholdRadS && predominantAxis != AxisType.NONE) {
            currentState = EngineState.LOCKED_COOLDOWN;
            stabilityStartTimestampMs = -1L;
            return new TriggerResult(true, predominantAxis, peak, currentState);
        }

        return new TriggerResult(false, AxisType.NONE, peak, currentState);
    }

    public static AxisType resolvePredominantAxis(float absX, float absY, float absZ) {
        if (absX == 0f && absY == 0f && absZ == 0f) {
            return AxisType.NONE;
        }
        if (absX >= absY && absX >= absZ) {
            return AxisType.X;
        }
        if (absY >= absX && absY >= absZ) {
            return AxisType.Y;
        }
        return AxisType.Z;
    }

    private float getAxisMagnitude(AxisType axis, float absX, float absY, float absZ) {
        switch (axis) {
            case X:
                return absX;
            case Y:
                return absY;
            case Z:
                return absZ;
            default:
                return 0f;
        }
    }
}
