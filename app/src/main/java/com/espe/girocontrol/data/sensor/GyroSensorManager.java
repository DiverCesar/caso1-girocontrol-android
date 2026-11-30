package com.espe.girocontrol.data.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import com.espe.girocontrol.domain.model.GyroReading;

public class GyroSensorManager implements SensorEventListener {

    public interface ReadingListener {
        void onGyroReading(GyroReading reading);
    }

    private final SensorManager sensorManager;
    private final Sensor gyroscopeSensor;
    private ReadingListener listener;
    private boolean registered = false;

    public GyroSensorManager(Context context) {
        this.sensorManager = (SensorManager) context.getApplicationContext()
                .getSystemService(Context.SENSOR_SERVICE);
        this.gyroscopeSensor = this.sensorManager != null
                ? this.sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
                : null;
    }

    public boolean isGyroscopeAvailable() {
        return gyroscopeSensor != null;
    }

    public String getSensorName() {
        if (gyroscopeSensor == null) {
            return "NO DETECTADO";
        }
        return gyroscopeSensor.getName();
    }

    public void startListening(ReadingListener listener) {
        this.listener = listener;
        if (sensorManager == null || gyroscopeSensor == null || registered) {
            return;
        }
        registered = sensorManager.registerListener(
                this,
                gyroscopeSensor,
                SensorManager.SENSOR_DELAY_GAME
        );
    }

    public void stopListening() {
        if (sensorManager != null && registered) {
            sensorManager.unregisterListener(this);
        }
        registered = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null
                || event.sensor.getType() != Sensor.TYPE_GYROSCOPE
                || event.values == null || event.values.length < 3) {
            return;
        }
        if (listener != null) {
            long timestampMs = event.timestamp / 1_000_000L;
            GyroReading reading = new GyroReading(
                    event.values[0],
                    event.values[1],
                    event.values[2],
                    timestampMs
            );
            listener.onGyroReading(reading);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No se requiere acción adicional para telemetría de velocidad angular.
    }
}
