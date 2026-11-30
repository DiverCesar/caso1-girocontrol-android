package com.espe.girocontrol.domain.model;

public class GyroReading {

    private final float x;
    private final float y;
    private final float z;
    private final long timestampMs;

    public GyroReading(float x, float y, float z, long timestampMs) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.timestampMs = timestampMs;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getZ() {
        return z;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public float getMaxAbsComponent() {
        return Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
    }
}
