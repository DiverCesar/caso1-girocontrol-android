package com.espe.girocontrol.presentation.customview;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.domain.model.AxisType;
import com.espe.girocontrol.domain.model.EngineState;
import com.espe.girocontrol.domain.usecase.GyroTriggerEngine;

public class GyroRadarView extends View {

    private static final float MAX_RADAR_RAD_S = 5.0f;

    private static final int COLOR_BG_CIRCLE = Color.parseColor("#0F1622");
    private static final int COLOR_BORDER = Color.parseColor("#233044");
    private static final int COLOR_GRID = Color.parseColor("#1E293B");
    private static final int COLOR_AXIS_X = Color.parseColor("#38BDF8");
    private static final int COLOR_AXIS_Y = Color.parseColor("#22C55E");
    private static final int COLOR_AXIS_Z = Color.parseColor("#F59E0B");
    private static final int COLOR_ALERT = Color.parseColor("#EF4444");
    private static final int COLOR_MUTED = Color.parseColor("#64748B");
    private static final int COLOR_TEXT_SEC = Color.parseColor("#94A3B8");

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stabilityRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thresholdRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vectorLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint coreHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shockwavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF zArcBounds = new RectF();

    private float targetX = 0f;
    private float targetY = 0f;
    private float targetZ = 0f;
    private float smoothX = 0f;
    private float smoothY = 0f;
    private float smoothZ = 0f;

    private float activationThreshold = Constants.DEFAULT_THRESHOLD_RAD_S;
    private final float stabilityThreshold = Constants.STABILITY_THRESHOLD_RAD_S;
    private EngineState engineState = EngineState.PAUSED;

    private float shockwaveProgress = 0f;
    private boolean shockwaveActive = false;
    private int shockwaveColor = COLOR_AXIS_X;
    private ValueAnimator shockwaveAnimator;

    public GyroRadarView(Context context) {
        super(context);
        init();
    }

    public GyroRadarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GyroRadarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;

        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(COLOR_BG_CIRCLE);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1.5f * density);
        borderPaint.setColor(COLOR_BORDER);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);
        gridPaint.setColor(COLOR_GRID);

        stabilityRingPaint.setStyle(Paint.Style.STROKE);
        stabilityRingPaint.setStrokeWidth(1.2f * density);
        stabilityRingPaint.setColor(COLOR_AXIS_Y);
        stabilityRingPaint.setAlpha(140);
        stabilityRingPaint.setPathEffect(new DashPathEffect(new float[]{6f * density, 5f * density}, 0f));

        thresholdRingPaint.setStyle(Paint.Style.STROKE);
        thresholdRingPaint.setStrokeWidth(1.8f * density);
        thresholdRingPaint.setColor(COLOR_AXIS_X);
        thresholdRingPaint.setAlpha(190);

        vectorLinePaint.setStyle(Paint.Style.STROKE);
        vectorLinePaint.setStrokeWidth(2.2f * density);
        vectorLinePaint.setStrokeCap(Paint.Cap.ROUND);

        coreHaloPaint.setStyle(Paint.Style.FILL);

        corePaint.setStyle(Paint.Style.FILL);

        zArcPaint.setStyle(Paint.Style.STROKE);
        zArcPaint.setStrokeWidth(3f * density);
        zArcPaint.setStrokeCap(Paint.Cap.ROUND);

        shockwavePaint.setStyle(Paint.Style.STROKE);
        shockwavePaint.setStrokeWidth(3f * density);

        labelPaint.setColor(COLOR_TEXT_SEC);
        labelPaint.setTextSize(10f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true);
    }

    public void updateTelemetry(float x, float y, float z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        postInvalidateOnAnimation();
    }

    public void setActivationThreshold(float thresholdRadS) {
        this.activationThreshold = thresholdRadS;
        invalidate();
    }

    public void setEngineState(EngineState state) {
        if (state != null) {
            this.engineState = state;
            invalidate();
        }
    }

    public void triggerShockwave(AxisType axis) {
        if (shockwaveAnimator != null) {
            shockwaveAnimator.cancel();
        }
        shockwaveColor = colorForAxis(axis);
        shockwaveActive = true;
        shockwaveAnimator = ValueAnimator.ofFloat(0f, 1f);
        shockwaveAnimator.setDuration(550L);
        shockwaveAnimator.setInterpolator(new DecelerateInterpolator());
        shockwaveAnimator.addUpdateListener(anim -> {
            shockwaveProgress = (float) anim.getAnimatedValue();
            if (shockwaveProgress >= 0.99f) {
                shockwaveActive = false;
            }
            invalidate();
        });
        shockwaveAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (shockwaveAnimator != null) {
            shockwaveAnimator.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) {
            return;
        }

        // Interpolación suave hacia la lectura actual (60fps)
        float lerp = 0.28f;
        smoothX += (targetX - smoothX) * lerp;
        smoothY += (targetY - smoothY) * lerp;
        smoothZ += (targetZ - smoothZ) * lerp;

        float cx = width / 2f;
        float cy = height / 2f;
        float density = getResources().getDisplayMetrics().density;
        float padding = 14f * density;
        float maxRadius = Math.min(cx, cy) - padding;
        if (maxRadius <= 0f) {
            return;
        }

        // Fondo circular táctico y retícula base
        canvas.drawCircle(cx, cy, maxRadius, bgPaint);
        canvas.drawCircle(cx, cy, maxRadius, borderPaint);

        // Cruz cardinal y diagonales de calibración
        canvas.drawLine(cx - maxRadius, cy, cx + maxRadius, cy, gridPaint);
        canvas.drawLine(cx, cy - maxRadius, cx, cy + maxRadius, gridPaint);
        float diag = (float) (maxRadius * Math.cos(Math.PI / 4.0));
        canvas.drawLine(cx - diag, cy - diag, cx + diag, cy + diag, gridPaint);
        canvas.drawLine(cx - diag, cy + diag, cx + diag, cy - diag, gridPaint);

        // Anillo interior: zona de estabilidad (0.45 rad/s)
        float stabilityRadius = maxRadius * Math.min(1f, stabilityThreshold / MAX_RADAR_RAD_S);
        canvas.drawCircle(cx, cy, stabilityRadius, stabilityRingPaint);

        // Anillo exterior: umbral de disparo configurado
        float thresholdRadius = maxRadius * Math.min(0.92f, activationThreshold / MAX_RADAR_RAD_S);
        thresholdRingPaint.setColor(resolveRingColor());
        thresholdRingPaint.setAlpha(engineState == EngineState.LOCKED_COOLDOWN ? 220 : 170);
        canvas.drawCircle(cx, cy, thresholdRadius, thresholdRingPaint);

        // Etiquetas cardinales sutiles
        canvas.drawText("Y+", cx, cy - maxRadius + 14f * density, labelPaint);
        canvas.drawText("Y-", cx, cy + maxRadius - 6f * density, labelPaint);
        canvas.drawText("X-", cx - maxRadius + 14f * density, cy + 4f * density, labelPaint);
        canvas.drawText("X+", cx + maxRadius - 14f * density, cy + 4f * density, labelPaint);

        // Onda expansiva al disparar acción
        if (shockwaveActive) {
            float waveRadius = maxRadius * shockwaveProgress;
            int alpha = (int) (255 * (1f - shockwaveProgress));
            shockwavePaint.setColor(shockwaveColor);
            shockwavePaint.setAlpha(Math.max(0, alpha));
            canvas.drawCircle(cx, cy, waveRadius, shockwavePaint);
        }

        // Cálculo de posición del núcleo vectorial
        float absX = Math.abs(smoothX);
        float absY = Math.abs(smoothY);
        float absZ = Math.abs(smoothZ);

        float normX = Math.max(-1f, Math.min(1f, smoothX / MAX_RADAR_RAD_S));
        float normY = Math.max(-1f, Math.min(1f, smoothY / MAX_RADAR_RAD_S));
        float radialNorm = (float) Math.hypot(normX, normY);
        if (radialNorm > 1f) {
            normX /= radialNorm;
            normY /= radialNorm;
        }

        float dotX = cx + normX * maxRadius * 0.92f;
        float dotY = cy - normY * maxRadius * 0.92f;

        int activeColor = resolveCoreColor(absX, absY, absZ);

        // Línea vectorial desde centro al núcleo
        vectorLinePaint.setColor(activeColor);
        vectorLinePaint.setAlpha(180);
        canvas.drawLine(cx, cy, dotX, dotY, vectorLinePaint);

        // Arco indicador de rotación en Z alrededor del núcleo
        float zSweep = Math.max(-160f, Math.min(160f, (smoothZ / MAX_RADAR_RAD_S) * 160f));
        if (Math.abs(zSweep) > 4f) {
            float arcRadius = 18f * density;
            zArcBounds.set(dotX - arcRadius, dotY - arcRadius, dotX + arcRadius, dotY + arcRadius);
            zArcPaint.setColor(COLOR_AXIS_Z);
            zArcPaint.setAlpha(210);
            canvas.drawArc(zArcBounds, -90f, zSweep, false, zArcPaint);
        }

        // Halo y núcleo luminoso
        coreHaloPaint.setColor(activeColor);
        coreHaloPaint.setAlpha(65);
        canvas.drawCircle(dotX, dotY, 16f * density, coreHaloPaint);

        corePaint.setColor(activeColor);
        canvas.drawCircle(dotX, dotY, 8f * density, corePaint);

        // Continuar animando suavemente hasta converger
        if (Math.abs(targetX - smoothX) > 0.01f
                || Math.abs(targetY - smoothY) > 0.01f
                || Math.abs(targetZ - smoothZ) > 0.01f) {
            postInvalidateOnAnimation();
        }
    }

    private int resolveRingColor() {
        switch (engineState) {
            case READY:
                return COLOR_AXIS_Y;
            case LOCKED_COOLDOWN:
                return COLOR_ALERT;
            case SENSOR_MISSING:
            case PAUSED:
            default:
                return COLOR_MUTED;
        }
    }

    private int resolveCoreColor(float absX, float absY, float absZ) {
        if (engineState == EngineState.SENSOR_MISSING || engineState == EngineState.PAUSED) {
            return COLOR_MUTED;
        }
        if (engineState == EngineState.LOCKED_COOLDOWN) {
            return COLOR_ALERT;
        }
        AxisType dominant = GyroTriggerEngine.resolvePredominantAxis(absX, absY, absZ);
        float maxVal = Math.max(absX, Math.max(absY, absZ));
        if (maxVal < stabilityThreshold) {
            return COLOR_AXIS_Y;
        }
        return colorForAxis(dominant);
    }

    private int colorForAxis(AxisType axis) {
        switch (axis) {
            case X:
                return COLOR_AXIS_X;
            case Y:
                return COLOR_AXIS_Y;
            case Z:
                return COLOR_AXIS_Z;
            default:
                return COLOR_TEXT_SEC;
        }
    }
}
