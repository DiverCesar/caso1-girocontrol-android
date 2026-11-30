package com.espe.girocontrol.presentation.ui.historial;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.espe.girocontrol.R;
import com.espe.girocontrol.databinding.FragmentHistorialBinding;
import com.espe.girocontrol.presentation.viewmodel.GiroViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public class HistorialFragment extends Fragment {

    private FragmentHistorialBinding binding;
    private GiroViewModel viewModel;
    private HistorialAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHistorialBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(GiroViewModel.class);

        adapter = new HistorialAdapter();
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistory.setAdapter(adapter);

        binding.btnClearHistory.setOnClickListener(v -> confirmClearHistory());

        viewModel.getActionLogs().observe(getViewLifecycleOwner(), logs -> {
            int count = logs != null ? logs.size() : 0;
            binding.tvTotalCount.setText(String.format(Locale.getDefault(), "%02d EJECUCIONES", count));
            adapter.submitList(logs);

            boolean isEmpty = count == 0;
            binding.llEmptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            binding.rvHistory.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
            binding.btnClearHistory.setEnabled(!isEmpty);
            binding.btnClearHistory.setAlpha(isEmpty ? 0.35f : 1.0f);
        });
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && viewModel != null) {
            viewModel.loadHistory();
        }
    }

    private void confirmClearHistory() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_clear_title)
                .setMessage(R.string.dialog_clear_message)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setPositiveButton(R.string.dialog_confirm, (dialog, which) -> viewModel.clearHistory())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
