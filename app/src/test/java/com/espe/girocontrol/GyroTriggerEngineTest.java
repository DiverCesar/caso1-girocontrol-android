package com.espe.girocontrol;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.domain.model.AxisType;
import com.espe.girocontrol.domain.model.EngineState;
import com.espe.girocontrol.domain.model.GyroReading;
import com.espe.girocontrol.domain.model.TriggerResult;
import com.espe.girocontrol.domain.usecase.GyroTriggerEngine;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GyroTriggerEngineTest {

    @Test
    public void movimientosInferioresAlUmbralSonIgnorados() {
        GyroTriggerEngine engine = new GyroTriggerEngine(true);

        TriggerResult r1 = engine.processReading(new GyroReading(1.2f, -2.1f, 2.79f, 1000L));
        assertFalse(r1.isTriggered());
        assertEquals(AxisType.NONE, r1.getAxis());
        assertEquals(EngineState.READY, r1.getState());

        TriggerResult r2 = engine.processReading(new GyroReading(0.0f, 0.0f, 0.0f, 1050L));
        assertFalse(r2.isTriggered());
        assertEquals(AxisType.NONE, r2.getAxis());
        assertEquals(EngineState.READY, r2.getState());
    }

    @Test
    public void seleccionaCorrectamenteEjePredominanteX_Y_Z() {
        // Eje X predominante (Word)
        GyroTriggerEngine engineX = new GyroTriggerEngine(true);
        TriggerResult resX = engineX.processReading(new GyroReading(-3.4f, 2.9f, 1.5f, 100L));
        assertTrue(resX.isTriggered());
        assertEquals(AxisType.X, resX.getAxis());
        assertEquals(3.4f, resX.getPeakValue(), 0.001f);
        assertEquals(EngineState.LOCKED_COOLDOWN, resX.getState());

        // Eje Y predominante (Browser)
        GyroTriggerEngine engineY = new GyroTriggerEngine(true);
        TriggerResult resY = engineY.processReading(new GyroReading(2.1f, 3.6f, -3.1f, 200L));
        assertTrue(resY.isTriggered());
        assertEquals(AxisType.Y, resY.getAxis());
        assertEquals(3.6f, resY.getPeakValue(), 0.001f);
        assertEquals(EngineState.LOCKED_COOLDOWN, resY.getState());

        // Eje Z predominante (Media)
        GyroTriggerEngine engineZ = new GyroTriggerEngine(true);
        TriggerResult resZ = engineZ.processReading(new GyroReading(1.0f, -2.0f, -4.1f, 300L));
        assertTrue(resZ.isTriggered());
        assertEquals(AxisType.Z, resZ.getAxis());
        assertEquals(4.1f, resZ.getPeakValue(), 0.001f);
        assertEquals(EngineState.LOCKED_COOLDOWN, resZ.getState());
    }

    @Test
    public void bloqueoEstrictoAntiRepeticionMientrasMovimientoContinuaSobreUmbral() {
        GyroTriggerEngine engine = new GyroTriggerEngine(true);

        TriggerResult first = engine.processReading(new GyroReading(3.2f, 0.5f, 0.2f, 1000L));
        assertTrue(first.isTriggered());
        assertEquals(AxisType.X, first.getAxis());
        assertEquals(EngineState.LOCKED_COOLDOWN, first.getState());

        // Múltiples lecturas posteriores por encima del umbral NO deben volver a disparar
        for (int i = 1; i <= 10; i++) {
            TriggerResult followUp = engine.processReading(
                    new GyroReading(4.0f, 3.8f, 3.9f, 1000L + (i * 50L))
            );
            assertFalse(followUp.isTriggered());
            assertEquals(AxisType.NONE, followUp.getAxis());
            assertEquals(EngineState.LOCKED_COOLDOWN, followUp.getState());
        }
    }

    @Test
    public void desbloqueoExclusivoTrasEstabilidadContinuaDuranteVentanaConfirmacion() {
        GyroTriggerEngine engine = new GyroTriggerEngine(true);

        // 1. Disparo inicial en Y
        TriggerResult trigger1 = engine.processReading(new GyroReading(0.3f, 3.1f, 0.2f, 1000L));
        assertTrue(trigger1.isTriggered());
        assertEquals(EngineState.LOCKED_COOLDOWN, engine.getCurrentState());

        // 2. Comienza estabilidad en t=1100
        TriggerResult calmStart = engine.processReading(new GyroReading(0.1f, 0.2f, -0.3f, 1100L));
        assertFalse(calmStart.isTriggered());
        assertEquals(EngineState.LOCKED_COOLDOWN, calmStart.getState());

        // 3. A los 300ms (< 350ms) sigue bloqueado
        TriggerResult calm300 = engine.processReading(new GyroReading(0.1f, 0.1f, 0.1f, 1400L));
        assertEquals(EngineState.LOCKED_COOLDOWN, calm300.getState());

        // 4. Si un eje supera 0.45 rad/s antes de cumplir 350ms, se reinicia el temporizador
        TriggerResult spike = engine.processReading(new GyroReading(0.1f, 0.46f, 0.1f, 1420L));
        assertEquals(EngineState.LOCKED_COOLDOWN, spike.getState());

        // 5. Nueva ventana estable desde t=1500 hasta t=1849 (349ms): aún bloqueado
        engine.processReading(new GyroReading(0.1f, 0.1f, 0.1f, 1500L));
        TriggerResult almostReady = engine.processReading(new GyroReading(0.2f, 0.2f, 0.2f, 1849L));
        assertEquals(EngineState.LOCKED_COOLDOWN, almostReady.getState());

        // 6. En t=1850 (>= 350ms continuos < 0.45 rad/s): regresa a READY
        TriggerResult unlocked = engine.processReading(new GyroReading(0.1f, 0.1f, 0.1f, 1850L));
        assertFalse(unlocked.isTriggered());
        assertEquals(EngineState.READY, unlocked.getState());

        // 7. Ahora sí permite un nuevo disparo
        TriggerResult trigger2 = engine.processReading(new GyroReading(0.4f, 0.2f, 3.3f, 1900L));
        assertTrue(trigger2.isTriggered());
        assertEquals(AxisType.Z, trigger2.getAxis());
        assertEquals(EngineState.LOCKED_COOLDOWN, trigger2.getState());
    }

    @Test
    public void comportamientoSeguroSinSensorDeGiroscopio() {
        GyroTriggerEngine engine = new GyroTriggerEngine(false);
        assertEquals(EngineState.SENSOR_MISSING, engine.getCurrentState());

        // Intentar habilitar monitoreo sin sensor no debe armar el motor
        engine.setMonitoringEnabled(true);
        assertEquals(EngineState.SENSOR_MISSING, engine.getCurrentState());
        assertFalse(engine.isMonitoringEnabled());

        // Lecturas altas o nulas no lanzan excepciones ni disparan acciones
        TriggerResult resHigh = engine.processReading(new GyroReading(10.0f, 10.0f, 10.0f, 500L));
        assertFalse(resHigh.isTriggered());
        assertEquals(AxisType.NONE, resHigh.getAxis());
        assertEquals(EngineState.SENSOR_MISSING, resHigh.getState());

        TriggerResult resNull = engine.processReading(null);
        assertFalse(resNull.isTriggered());
        assertEquals(EngineState.SENSOR_MISSING, resNull.getState());

        // Verificación de cambio de umbral respetando umbral mínimo
        engine.setActivationThresholdRadS(Constants.THRESHOLD_SOFT_RAD_S);
        assertEquals(Constants.THRESHOLD_SOFT_RAD_S, engine.getActivationThresholdRadS(), 0.001f);
    }
}
