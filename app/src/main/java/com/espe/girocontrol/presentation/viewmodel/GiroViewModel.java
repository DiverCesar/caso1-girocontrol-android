package com.espe.girocontrol.presentation.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.data.launcher.AppIntentLauncher;
import com.espe.girocontrol.data.repository.ActionLogRepositoryImpl;
import com.espe.girocontrol.data.sensor.GyroSensorManager;
import com.espe.girocontrol.domain.model.ActionLog;
import com.espe.girocontrol.domain.model.AxisType;
import com.espe.girocontrol.domain.model.EngineState;
import com.espe.girocontrol.domain.model.GyroReading;
import com.espe.girocontrol.domain.model.TriggerResult;
import com.espe.girocontrol.domain.repository.ActionLogRepository;
import com.espe.girocontrol.domain.usecase.GyroTriggerEngine;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public class GiroViewModel extends AndroidViewModel implements GyroSensorManager.ReadingListener {

    public static class TriggerEvent {
        private final long eventId;
        private final AxisType axis;
        private final float peakValue;
        private final AppIntentLauncher.LaunchOutcome outcome;
        private boolean consumed = false;

        public TriggerEvent(long eventId, AxisType axis, float peakValue, AppIntentLauncher.LaunchOutcome outcome) {
            this.eventId = eventId;
            this.axis = axis;
            this.peakValue = peakValue;
            this.outcome = outcome;
        }

        public long getEventId() {
            return eventId;
        }

        public AxisType getAxis() {
            return axis;
        }

        public float getPeakValue() {
            return peakValue;
        }

        public AppIntentLauncher.LaunchOutcome getOutcome() {
            return outcome;
        }

        public boolean consumeIfPending() {
            if (consumed) {
                return false;
            }
            consumed = true;
            return true;
        }
    }

    public static class AppAvailability {
        public final boolean wordInstalled;
        public final boolean browserAvailable;
        public final boolean mediaAvailable;

        public AppAvailability(boolean wordInstalled, boolean browserAvailable, boolean mediaAvailable) {
            this.wordInstalled = wordInstalled;
            this.browserAvailable = browserAvailable;
            this.mediaAvailable = mediaAvailable;
        }
    }

    private final GyroSensorManager sensorManager;
    private final GyroTriggerEngine triggerEngine;
    private final ActionLogRepository logRepository;
    private final AppIntentLauncher intentLauncher;
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private final AtomicLong eventSequence = new AtomicLong(0L);

    private final MutableLiveData<GyroReading> currentReading =
            new MutableLiveData<>(new GyroReading(0f, 0f, 0f, 0L));
    private final MutableLiveData<EngineState> engineState = new MutableLiveData<>();
    private final MutableLiveData<Float> activationThreshold =
            new MutableLiveData<>(Constants.DEFAULT_THRESHOLD_RAD_S);
    private final MutableLiveData<Boolean> sensorAvailable = new MutableLiveData<>();
    private final MutableLiveData<String> sensorName = new MutableLiveData<>();
    private final MutableLiveData<Boolean> monitoringActive = new MutableLiveData<>(false);
    private final MutableLiveData<TriggerEvent> triggerEvent = new MutableLiveData<>();
    private final MutableLiveData<List<ActionLog>> actionLogs =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<AppAvailability> appAvailability = new MutableLiveData<>();

    public GiroViewModel(@NonNull Application application) {
        super(application);
        this.sensorManager = new GyroSensorManager(application);
        boolean hasGyro = sensorManager.isGyroscopeAvailable();
        this.triggerEngine = new GyroTriggerEngine(hasGyro);
        this.triggerEngine.setMonitoringEnabled(false);

        this.logRepository = new ActionLogRepositoryImpl(application);
        this.intentLauncher = new AppIntentLauncher(application);

        sensorAvailable.setValue(hasGyro);
        sensorName.setValue(sensorManager.getSensorName());
        engineState.setValue(triggerEngine.getCurrentState());
        monitoringActive.setValue(false);

        refreshAppAvailability();
        loadHistory();
    }

    public LiveData<GyroReading> getCurrentReading() {
        return currentReading;
    }

    public LiveData<EngineState> getEngineState() {
        return engineState;
    }

    public LiveData<Float> getActivationThreshold() {
        return activationThreshold;
    }

    public LiveData<Boolean> getSensorAvailable() {
        return sensorAvailable;
    }

    public LiveData<String> getSensorName() {
        return sensorName;
    }

    public LiveData<Boolean> getMonitoringActive() {
        return monitoringActive;
    }

    public LiveData<TriggerEvent> getTriggerEvent() {
        return triggerEvent;
    }

    public LiveData<List<ActionLog>> getActionLogs() {
        return actionLogs;
    }

    public LiveData<AppAvailability> getAppAvailability() {
        return appAvailability;
    }

    public void checkSensorHardware() {
        boolean hasGyro = sensorManager.isGyroscopeAvailable();
        sensorAvailable.setValue(hasGyro);
        sensorName.setValue(sensorManager.getSensorName());
        triggerEngine.setSensorAvailable(hasGyro);
        engineState.setValue(triggerEngine.getCurrentState());
        if (!hasGyro) {
            monitoringActive.setValue(false);
        }
    }

    public void startSensorStream() {
        checkSensorHardware();
        if (sensorManager.isGyroscopeAvailable()) {
            sensorManager.startListening(this);
        }
    }

    public void stopSensorStream() {
        sensorManager.stopListening();
    }

    public void setMonitoringEnabled(boolean enabled) {
        checkSensorHardware();
        if (!sensorManager.isGyroscopeAvailable()) {
            triggerEngine.setMonitoringEnabled(false);
            monitoringActive.setValue(false);
            engineState.setValue(EngineState.SENSOR_MISSING);
            return;
        }
        triggerEngine.setMonitoringEnabled(enabled);
        monitoringActive.setValue(enabled);
        engineState.setValue(triggerEngine.getCurrentState());
    }

    public void toggleMonitoring() {
        boolean current = Boolean.TRUE.equals(monitoringActive.getValue());
        setMonitoringEnabled(!current);
    }

    public void setSensitivityThreshold(float thresholdRadS) {
        triggerEngine.setActivationThresholdRadS(thresholdRadS);
        activationThreshold.setValue(triggerEngine.getActivationThresholdRadS());
    }

    public void refreshAppAvailability() {
        appAvailability.setValue(new AppAvailability(
                intentLauncher.isWordInstalled(),
                intentLauncher.isBrowserAvailable(),
                intentLauncher.isMediaPlayerAvailable()
        ));
    }

    public void loadHistory() {
        dbExecutor.execute(() -> {
            List<ActionLog> logs = logRepository.getAllLogs();
            actionLogs.postValue(logs);
        });
    }

    public void clearHistory() {
        dbExecutor.execute(() -> {
            logRepository.clearAllLogs();
            actionLogs.postValue(Collections.emptyList());
        });
    }

    @Override
    public void onGyroReading(GyroReading reading) {
        currentReading.postValue(reading);

        EngineState previousState = triggerEngine.getCurrentState();
        TriggerResult result = triggerEngine.processReading(reading);
        EngineState nextState = result.getState();

        if (nextState != previousState) {
            engineState.postValue(nextState);
        }

        if (result.isTriggered() && result.getAxis() != AxisType.NONE) {
            handleTriggeredAction(result);
        }
    }

    private void handleTriggeredAction(TriggerResult result) {
        AppIntentLauncher.LaunchOutcome outcome = intentLauncher.launchForAxis(result.getAxis());
        triggerEvent.postValue(new TriggerEvent(
                eventSequence.incrementAndGet(),
                result.getAxis(),
                result.getPeakValue(),
                outcome
        ));

        Date now = new Date();
        String fecha = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(now);
        String hora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now);

        ActionLog entry = new ActionLog(
                fecha,
                hora,
                result.getAxis(),
                outcome.getAppName(),
                outcome.getStatus(),
                result.getPeakValue()
        );

        dbExecutor.execute(() -> {
            logRepository.insertLog(entry);
            List<ActionLog> updated = logRepository.getAllLogs();
            actionLogs.postValue(updated);
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        sensorManager.stopListening();
        dbExecutor.shutdown();
    }
}
