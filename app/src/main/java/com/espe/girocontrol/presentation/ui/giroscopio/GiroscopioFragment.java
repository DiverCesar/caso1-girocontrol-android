package com.espe.girocontrol.presentation.ui.giroscopio;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.espe.girocontrol.R;
import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.databinding.FragmentGiroscopioBinding;
import com.espe.girocontrol.domain.model.EngineState;
import com.espe.girocontrol.domain.model.GyroReading;
import com.espe.girocontrol.presentation.viewmodel.GiroViewModel;

import java.util.Locale;

public class GiroscopioFragment extends Fragment {

    private static final float MAX_BAR_RAD_S = 5.0f;

    private FragmentGiroscopioBinding binding;
    private GiroViewModel viewModel;
    private ObjectAnimator pillPulseAnimator;
    private float currentThreshold = Constants.DEFAULT_THRESHOLD_RAD_S;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentGiroscopioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GiroViewModel.class);

        binding.btnToggleMonitoring.setOnClickListener(v -> viewModel.toggleMonitoring());
        binding.btnDismissAlert.setOnClickListener(v -> binding.llAlertBanner.setVisibility(View.GONE));

        binding.trackX.post(() -> updateThresholdMarkers(currentThreshold));
        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getCurrentReading().observe(getViewLifecycleOwner(), this::renderTelemetry);

        viewModel.getActivationThreshold().observe(getViewLifecycleOwner(), threshold -> {
            currentThreshold = threshold != null ? threshold : Constants.DEFAULT_THRESHOLD_RAD_S;
            binding.tvThresholdBadge.setText(String.format(Locale.US, "%.1f rad/s", currentThreshold));
            binding.gyroRadarView.setActivationThreshold(currentThreshold);
            updateThresholdMarkers(currentThreshold);
        });

        viewModel.getEngineState().observe(getViewLifecycleOwner(), this::renderEngineState);

        viewModel.getMonitoringActive().observe(getViewLifecycleOwner(), active -> {
            boolean isActive = Boolean.TRUE.equals(active);
            updateToggleButton(isActive);
        });

        viewModel.getSensorAvailable().observe(getViewLifecycleOwner(), available -> {
            boolean hasSensor = Boolean.TRUE.equals(available);
            binding.btnToggleMonitoring.setEnabled(hasSensor);
            binding.btnToggleMonitoring.setAlpha(hasSensor ? 1.0f : 0.45f);
            if (!hasSensor) {
                showAlertBanner("SIN SENSOR DE GIROSCOPIO EN EL DISPOSITIVO.");
            }
        });

        viewModel.getTriggerEvent().observe(getViewLifecycleOwner(), event -> {
            if (event == null || !event.consumeIfPending()) {
                return;
            }
            binding.gyroRadarView.triggerShockwave(event.getAxis());
            performTacticalHaptic();

            if (!event.getOutcome().isLaunched()) {
                String msg = event.getOutcome().getMessage();
                showAlertBanner(msg != null ? msg : "APLICACIÓN NO DISPONIBLE.");
            } else {
                binding.llAlertBanner.setVisibility(View.GONE);
            }
        });
    }

    private void renderTelemetry(GyroReading reading) {
        if (reading == null || binding == null) {
            return;
        }
        float x = reading.getX();
        float y = reading.getY();
        float z = reading.getZ();

        binding.tvValueX.setText(String.format(Locale.US, "%+.2f rad/s", x));
        binding.tvValueY.setText(String.format(Locale.US, "%+.2f rad/s", y));
        binding.tvValueZ.setText(String.format(Locale.US, "%+.2f rad/s", z));

        binding.gyroRadarView.updateTelemetry(x, y, z);

        updateBidirectionalBar(binding.trackX, binding.fillX, x);
        updateBidirectionalBar(binding.trackY, binding.fillY, y);
        updateBidirectionalBar(binding.trackZ, binding.fillZ, z);
    }

    private void renderEngineState(EngineState state) {
        if (state == null || binding == null) {
            return;
        }
        binding.gyroRadarView.setEngineState(state);

        int textColor;
        int pillBgTint;
        int iconRes;
        int labelRes;
        boolean shouldPulse = false;

        switch (state) {
            case READY:
                textColor = ContextCompat.getColor(requireContext(), R.color.axis_y_green);
                pillBgTint = ContextCompat.getColor(requireContext(), R.color.pill_bg_green);
                iconRes = R.drawable.ic_crosshair;
                labelRes = R.string.state_armed;
                shouldPulse = true;
                break;
            case LOCKED_COOLDOWN:
                textColor = ContextCompat.getColor(requireContext(), R.color.alert_crimson);
                pillBgTint = ContextCompat.getColor(requireContext(), R.color.pill_bg_red);
                iconRes = R.drawable.ic_lock;
                labelRes = R.string.state_locked;
                shouldPulse = true;
                break;
            case SENSOR_MISSING:
                textColor = ContextCompat.getColor(requireContext(), R.color.alert_crimson);
                pillBgTint = ContextCompat.getColor(requireContext(), R.color.pill_bg_red);
                iconRes = R.drawable.ic_warning;
                labelRes = R.string.state_no_sensor;
                break;
            case PAUSED:
            default:
                textColor = ContextCompat.getColor(requireContext(), R.color.state_muted);
                pillBgTint = ContextCompat.getColor(requireContext(), R.color.pill_bg_muted);
                iconRes = R.drawable.ic_pause;
                labelRes = R.string.state_paused;
                break;
        }

        binding.tvStatusLabel.setText(labelRes);
        binding.tvStatusLabel.setTextColor(textColor);
        binding.ivStatusIcon.setImageResource(iconRes);
        binding.ivStatusIcon.setImageTintList(ColorStateList.valueOf(textColor));
        binding.llStatusPill.setBackgroundTintList(ColorStateList.valueOf(pillBgTint));

        updatePillPulse(shouldPulse);
    }

    private void updatePillPulse(boolean pulse) {
        if (pillPulseAnimator != null) {
            pillPulseAnimator.cancel();
            pillPulseAnimator = null;
        }
        if (binding == null) {
            return;
        }
        binding.llStatusPill.setAlpha(1.0f);
        if (pulse) {
            pillPulseAnimator = ObjectAnimator.ofFloat(binding.llStatusPill, "alpha", 1.0f, 0.72f, 1.0f);
            pillPulseAnimator.setDuration(1100L);
            pillPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
            pillPulseAnimator.start();
        }
    }

    private void updateToggleButton(boolean active) {
        if (active) {
            binding.btnToggleMonitoring.setText(R.string.btn_pause);
            binding.btnToggleMonitoring.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.axis_z_amber)
            ));
        } else {
            binding.btnToggleMonitoring.setText(R.string.btn_activate);
            binding.btnToggleMonitoring.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.axis_y_green)
            ));
        }
    }

    private void updateBidirectionalBar(View track, View fill, float value) {
        int width = track.getWidth();
        if (width <= 0) {
            return;
        }
        float halfWidth = width / 2f;
        float ratio = Math.max(-1f, Math.min(1f, value / MAX_BAR_RAD_S));
        int barLength = Math.max(2, Math.round(Math.abs(ratio) * halfWidth));

        ViewGroup.LayoutParams lp = fill.getLayoutParams();
        if (lp.width != barLength) {
            lp.width = barLength;
            fill.setLayoutParams(lp);
        }
        if (ratio >= 0f) {
            fill.setTranslationX(halfWidth);
        } else {
            fill.setTranslationX(halfWidth - barLength);
        }
    }

    private void updateThresholdMarkers(float threshold) {
        if (binding == null) {
            return;
        }
        positionMarkersForTrack(binding.trackX, binding.threshLeftX, binding.threshRightX, threshold);
        positionMarkersForTrack(binding.trackY, binding.threshLeftY, binding.threshRightY, threshold);
        positionMarkersForTrack(binding.trackZ, binding.threshLeftZ, binding.threshRightZ, threshold);
    }

    private void positionMarkersForTrack(View track, View leftMarker, View rightMarker, float threshold) {
        int width = track.getWidth();
        if (width <= 0) {
            return;
        }
        float half = width / 2f;
        float ratio = Math.min(0.98f, threshold / MAX_BAR_RAD_S);
        float offset = ratio * half;
        leftMarker.setTranslationX(half - offset);
        rightMarker.setTranslationX(half + offset);
    }

    private void showAlertBanner(String message) {
        if (binding == null) {
            return;
        }
        binding.tvAlertMessage.setText(message);
        binding.llAlertBanner.setVisibility(View.VISIBLE);
    }

    private void performTacticalHaptic() {
        if (binding != null) {
            binding.gyroRadarView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
        Context context = getContext();
        if (context == null) {
            return;
        }
        try {
            Vibrator vibrator;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (SecurityException ignored) {
            // El feedback háptico de la vista sigue activo.
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (pillPulseAnimator != null) {
            pillPulseAnimator.cancel();
            pillPulseAnimator = null;
        }
        binding = null;
    }
}
