package com.thermoguard.app.ui.alert;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.thermoguard.app.R;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.databinding.FragmentAlertBinding;
import com.thermoguard.app.service.AlertNotificationService;
import com.thermoguard.app.viewmodel.AlertViewModel;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AlertFragment extends Fragment {

    private AlertViewModel viewModel;
    private FragmentAlertBinding binding;
    private AlertAdapter adapter;
    private boolean showHandled = false;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        binding = FragmentAlertBinding.inflate(i, c, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);
        viewModel = new ViewModelProvider(this).get(AlertViewModel.class);

        adapter = new AlertAdapter(
            a -> { viewModel.handleAlert(a.id); AlertNotificationService.stopSound(); refresh(); },
            a -> { viewModel.dismissAlert(a.id); AlertNotificationService.stopSound(); refresh(); });

        binding.alertRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.alertRecycler.setAdapter(adapter);

        // Status chips: unhandled / handled
        binding.chipUnhandled.setChecked(true);
        binding.chipUnhandled.setOnClickListener(btn -> { showHandled = false; refresh(); });
        binding.chipHandled.setOnClickListener(btn -> { showHandled = true; refresh(); });

        // Level chips
        binding.chipAll.setOnClickListener(btn -> refresh());
        binding.chipWarning.setOnClickListener(btn -> refresh());
        binding.chipCritical.setOnClickListener(btn -> refresh());
        binding.chipAll.setChecked(true);

        binding.btnHandleAll.setOnClickListener(btn -> {
            viewModel.handleAll();
            AlertNotificationService.stopSound();
            Toast.makeText(getContext(), "全部已处理", Toast.LENGTH_SHORT).show();
            refresh();
        });

        refresh();
    }

    private String levelFilter() {
        if (binding.chipWarning.isChecked()) return "warning";
        if (binding.chipCritical.isChecked()) return "critical";
        return "all";
    }

    private void refresh() {
        if (showHandled) {
            viewModel.getHandledAlerts().observe(getViewLifecycleOwner(), alerts -> {
                show(alerts, true);
            });
        } else {
            viewModel.getUnhandledAlerts().observe(getViewLifecycleOwner(), alerts -> {
                show(alerts, false);
            });
        }
    }

    private void show(List<AlertLogEntity> alerts, boolean handled) {
        if (alerts == null) alerts = new ArrayList<>();
        String lf = levelFilter();

        List<AlertLogEntity> filtered = new ArrayList<>();
        for (AlertLogEntity a : alerts) {
            if (lf.equals("all") || a.alertLevel.equals(lf)) filtered.add(a);
        }

        adapter.setAlerts(filtered);
        binding.alertCountText.setText(handled ? ("已处理: " + filtered.size() + " 条") : ("待处理: " + filtered.size() + " 条"));
        binding.emptyText.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        binding.alertRecycler.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
        binding.btnHandleAll.setVisibility(handled ? View.GONE : (filtered.isEmpty() ? View.GONE : View.VISIBLE));
    }

    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }

    // --- Adapter ---
    private static class AlertAdapter extends RecyclerView.Adapter<AlertAdapter.VH> {
        private List<AlertLogEntity> alerts = new ArrayList<>();
        private final OnAction handleL, dismissL;
        interface OnAction { void act(AlertLogEntity a); }
        AlertAdapter(OnAction h, OnAction d) { handleL = h; dismissL = d; }

        @NonNull @Override public VH onCreateViewHolder(@NonNull ViewGroup p, int vt) {
            View v = LayoutInflater.from(p.getContext()).inflate(R.layout.item_alert_log, p, false);
            return new VH(v);
        }
        @Override public void onBindViewHolder(@NonNull VH h, int p) { h.bind(alerts.get(p)); }
        @Override public int getItemCount() { return alerts.size(); }
        void setAlerts(List<AlertLogEntity> a) { alerts = a; notifyDataSetChanged(); }

        class VH extends RecyclerView.ViewHolder {
            android.widget.TextView levelBadge, timeAgo, sensorName, typeLabel, temp, thresholdInfo, handledLabel;
            com.google.android.material.button.MaterialButton btnHandle, btnDismiss;
            com.google.android.material.card.MaterialCardView cardRoot;

            VH(View v) {
                super(v);
                cardRoot = v.findViewById(R.id.alertCardRoot);
                levelBadge = v.findViewById(R.id.alertLevelBadge);
                timeAgo = v.findViewById(R.id.alertTimeAgo);
                sensorName = v.findViewById(R.id.alertSensorName);
                typeLabel = v.findViewById(R.id.alertTypeLabel);
                temp = v.findViewById(R.id.alertTemp);
                thresholdInfo = v.findViewById(R.id.alertThresholdInfo);
                handledLabel = v.findViewById(R.id.alertHandledLabel);
                btnHandle = v.findViewById(R.id.btnHandle);
                btnDismiss = v.findViewById(R.id.btnDismiss);
            }

            void bind(AlertLogEntity a) {
                sensorName.setText("传感器 #" + a.sensorId);
                temp.setText(String.format(Locale.getDefault(), "%.1f°C", a.currentTemp));
                typeLabel.setText(a.alertType.equals("high_temp") ? "高温" : "低温");

                // Level
                if (a.alertLevel.equals("emergency") || a.alertLevel.equals("critical")) {
                    levelBadge.setText("严重"); levelBadge.setBackgroundColor(0xFFFF4444);
                    temp.setTextColor(0xFFFF4444);
                } else {
                    levelBadge.setText("预警"); levelBadge.setBackgroundColor(0xFFFF6B35);
                    temp.setTextColor(0xFFFF6B35);
                }

                timeAgo.setText(formatTimeAgo(a.createdAt));
                thresholdInfo.setText("阈值: " + String.format(Locale.getDefault(), "%.1f°C", a.thresholdTemp)
                        + " | " + formatTimeAgo(a.createdAt));

                if (a.isHandled) {
                    cardRoot.setAlpha(0.5f);
                    handledLabel.setVisibility(View.VISIBLE);
                    btnHandle.setEnabled(false);
                    btnDismiss.setEnabled(false);
                } else {
                    cardRoot.setAlpha(1.0f);
                    handledLabel.setVisibility(View.GONE);
                    btnHandle.setEnabled(true);
                    btnDismiss.setEnabled(true);
                }

                btnHandle.setOnClickListener(v -> handleL.act(a));
                btnDismiss.setOnClickListener(v -> dismissL.act(a));
            }

            private String formatTimeAgo(long ts) {
                long diff = System.currentTimeMillis() - ts;
                if (diff < 60000) return "刚刚";
                if (diff < 3600000) return (diff / 60000) + "分钟前";
                if (diff < 86400000) return (diff / 3600000) + "小时前";
                return new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date(ts));
            }
        }
    }
}
