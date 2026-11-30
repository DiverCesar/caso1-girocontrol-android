package com.espe.girocontrol.presentation.ui.historial;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.espe.girocontrol.R;
import com.espe.girocontrol.core.Constants;
import com.espe.girocontrol.databinding.ItemActionLogBinding;
import com.espe.girocontrol.domain.model.ActionLog;
import com.espe.girocontrol.domain.model.AxisType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HistorialAdapter extends RecyclerView.Adapter<HistorialAdapter.LogViewHolder> {

    private final List<ActionLog> items = new ArrayList<>();

    public void submitList(List<ActionLog> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemActionLogBinding binding = ItemActionLogBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new LogViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {

        private final ItemActionLogBinding binding;

        LogViewHolder(ItemActionLogBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ActionLog log) {
            Context context = binding.getRoot().getContext();
            int axisColor = resolveAxisColor(context, log.getEje());

            binding.viewAxisStripe.setBackgroundColor(axisColor);
            binding.tvAxisBadge.setText(log.getEje().name());
            binding.tvAxisBadge.setTextColor(axisColor);

            binding.tvAppName.setText(log.getAplicacion());
            binding.tvDateTime.setText(String.format(Locale.getDefault(), "%s · %s", log.getFecha(), log.getHora()));
            binding.tvPeakValue.setText(String.format(Locale.US, "%.2f rad/s", log.getPicoRadS()));

            boolean opened = Constants.STATUS_OPENED.equalsIgnoreCase(log.getEstado());
            int statusTextColor = ContextCompat.getColor(
                    context,
                    opened ? R.color.axis_y_green : R.color.alert_crimson
            );
            int statusBgColor = ContextCompat.getColor(
                    context,
                    opened ? R.color.pill_bg_green : R.color.pill_bg_red
            );

            binding.tvStatusBadge.setText(opened ? R.string.badge_executed : R.string.badge_not_installed);
            binding.tvStatusBadge.setTextColor(statusTextColor);
            binding.tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(statusBgColor));
        }

        private int resolveAxisColor(Context context, AxisType axis) {
            switch (axis) {
                case X:
                    return ContextCompat.getColor(context, R.color.axis_x_cyan);
                case Y:
                    return ContextCompat.getColor(context, R.color.axis_y_green);
                case Z:
                    return ContextCompat.getColor(context, R.color.axis_z_amber);
                default:
                    return ContextCompat.getColor(context, R.color.state_muted);
            }
        }
    }
}
