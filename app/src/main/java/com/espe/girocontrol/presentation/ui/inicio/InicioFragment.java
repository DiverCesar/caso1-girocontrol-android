package com.espe.girocontrol.presentation.ui.inicio;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.espe.girocontrol.R;
import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.databinding.FragmentInicioBinding;
import com.espe.girocontrol.presentation.main.MainActivity;
import com.espe.girocontrol.presentation.viewmodel.GiroViewModel;
import com.google.android.material.button.MaterialButton;

public class InicioFragment extends Fragment {

    private FragmentInicioBinding binding;
    private GiroViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInicioBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GiroViewModel.class);

        setupListeners();
        observeViewModel();
    }

    private void setupListeners() {
        binding.btnPresetSoft.setOnClickListener(v ->
                viewModel.setSensitivityThreshold(Constants.THRESHOLD_SOFT_RAD_S));
        binding.btnPresetNormal.setOnClickListener(v ->
                viewModel.setSensitivityThreshold(Constants.THRESHOLD_NORMAL_RAD_S));
        binding.btnPresetStrong.setOnClickListener(v ->
                viewModel.setSensitivityThreshold(Constants.THRESHOLD_STRONG_RAD_S));

        binding.btnOpenHud.setOnClickListener(v -> {
            if (Boolean.TRUE.equals(viewModel.getSensorAvailable().getValue())) {
                viewModel.setMonitoringEnabled(true);
            }
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToGiroscopio();
            }
        });
    }

    private void observeViewModel() {
        viewModel.getSensorAvailable().observe(getViewLifecycleOwner(), available -> {
            boolean hasSensor = Boolean.TRUE.equals(available);
            int color = ContextCompat.getColor(
                    requireContext(),
                    hasSensor ? R.color.axis_y_green : R.color.alert_crimson
            );
            binding.viewSensorLed.setBackgroundTintList(ColorStateList.valueOf(color));
            binding.tvHardwareStatus.setText(hasSensor ? R.string.sensor_active : R.string.sensor_missing);
            binding.tvHardwareStatus.setTextColor(color);
        });

        viewModel.getSensorName().observe(getViewLifecycleOwner(), name -> {
            String label = (name != null && !name.isEmpty()) ? name : "NO DETECTADO";
            binding.tvSensorModel.setText("GYROSCOPE · " + label);
        });

        viewModel.getActivationThreshold().observe(getViewLifecycleOwner(), threshold -> {
            float val = threshold != null ? threshold : Constants.DEFAULT_THRESHOLD_RAD_S;
            updatePresetSelection(val);
        });

        viewModel.getAppAvailability().observe(getViewLifecycleOwner(), availability -> {
            if (availability == null) {
                return;
            }
            updateAvailabilityBadge(
                    binding.tvBadgeWord,
                    availability.wordInstalled,
                    R.string.badge_ready,
                    R.color.axis_x_cyan
            );
            updateAvailabilityBadge(
                    binding.tvBadgeBrowser,
                    availability.browserAvailable,
                    R.string.badge_available,
                    R.color.axis_y_green
            );
            updateAvailabilityBadge(
                    binding.tvBadgeMedia,
                    availability.mediaAvailable,
                    R.string.badge_available,
                    R.color.axis_z_amber
            );
        });
    }

    private void updateAvailabilityBadge(TextView badge, boolean available, int okTextRes, int okColorRes) {
        if (available) {
            badge.setText(okTextRes);
            badge.setTextColor(ContextCompat.getColor(requireContext(), okColorRes));
        } else {
            badge.setText(R.string.badge_not_installed);
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.alert_crimson));
        }
    }

    private void updatePresetSelection(float threshold) {
        stylePresetButton(binding.btnPresetSoft, Math.abs(threshold - Constants.THRESHOLD_SOFT_RAD_S) < 0.05f);
        stylePresetButton(binding.btnPresetNormal, Math.abs(threshold - Constants.THRESHOLD_NORMAL_RAD_S) < 0.05f);
        stylePresetButton(binding.btnPresetStrong, Math.abs(threshold - Constants.THRESHOLD_STRONG_RAD_S) < 0.05f);
    }

    private void stylePresetButton(MaterialButton button, boolean selected) {
        int strokeColor = ContextCompat.getColor(
                requireContext(),
                selected ? R.color.axis_x_cyan : R.color.border_tactical
        );
        int bgColor = ContextCompat.getColor(
                requireContext(),
                selected ? R.color.pill_bg_cyan : R.color.surface_panel
        );
        int textColor = ContextCompat.getColor(
                requireContext(),
                selected ? R.color.axis_x_cyan : R.color.text_primary
        );
        button.setStrokeColor(ColorStateList.valueOf(strokeColor));
        button.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
