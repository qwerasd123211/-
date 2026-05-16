package com.thermoguard.app.ui.alert;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.thermoguard.app.R;
import com.thermoguard.app.widget.AlertPulseBorder;

public class AlertDialogFragment extends androidx.fragment.app.DialogFragment {

    private static final String ARG_SENSOR_NAME = "sensor_name";
    private static final String ARG_CURRENT_TEMP = "current_temp";
    private static final String ARG_THRESHOLD_TEMP = "threshold_temp";
    private static final String ARG_TIMESTAMP = "timestamp";
    private static final String ARG_ALERT_TYPE = "alert_type";

    public static AlertDialogFragment newInstance(String sensorName, double currentTemp,
                                                   double thresholdTemp, long timestamp,
                                                   String alertType) {
        AlertDialogFragment fragment = new AlertDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SENSOR_NAME, sensorName);
        args.putDouble(ARG_CURRENT_TEMP, currentTemp);
        args.putDouble(ARG_THRESHOLD_TEMP, thresholdTemp);
        args.putLong(ARG_TIMESTAMP, timestamp);
        args.putString(ARG_ALERT_TYPE, alertType);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle args = getArguments();
        String sensorName = args != null ? args.getString(ARG_SENSOR_NAME, "") : "";
        double currentTemp = args != null ? args.getDouble(ARG_CURRENT_TEMP, 0) : 0;
        double thresholdTemp = args != null ? args.getDouble(ARG_THRESHOLD_TEMP, 0) : 0;
        long timestamp = args != null ? args.getLong(ARG_TIMESTAMP, 0) : 0;
        String alertType = args != null ? args.getString(ARG_ALERT_TYPE, "high_temp") : "high_temp";

        String title = alertType.equals("high_temp")
                ? getString(R.string.alert_high_temp)
                : getString(R.string.alert_low_temp);

        double deviation = currentTemp - thresholdTemp;
        String message = sensorName + ": " + String.format("%.1f", currentTemp) + " C\n"
                + "阈值: " + String.format("%.1f", thresholdTemp) + " C\n"
                + "超阈值: " + (deviation > 0 ? "+" : "") + String.format("%.1f", deviation) + " C";

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Dismiss", (dialog, which) -> dismiss())
                .setNegativeButton(getString(R.string.alert_handle), (dialog, which) -> {
                    dismiss();
                })
                .create();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }
}
