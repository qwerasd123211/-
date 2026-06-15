package com.thermoguard.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.databinding.ItemSensorCardBinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SensorCardAdapter extends RecyclerView.Adapter<SensorCardAdapter.ViewHolder> {

    private List<SensorConfigEntity> sensors = new ArrayList<>();
    private Map<Long, TemperatureLogEntity> readings = new HashMap<>();
    private OnSensorClickListener clickListener;
    private OnSensorToggleListener toggleListener;
    private SharedPrefsManager prefs;

    public interface OnSensorClickListener {
        void onSensorClick(SensorConfigEntity sensor);
    }

    public interface OnSensorToggleListener {
        void onSensorToggle(SensorConfigEntity sensor, boolean enabled);
    }

    public SensorCardAdapter(OnSensorClickListener clickListener,
                             OnSensorToggleListener toggleListener,
                             SharedPrefsManager prefs) {
        this.clickListener = clickListener;
        this.toggleListener = toggleListener;
        this.prefs = prefs;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSensorCardBinding binding = ItemSensorCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SensorConfigEntity sensor = sensors.get(position);
        TemperatureLogEntity reading = readings.get(sensor.id);
        holder.bind(sensor, reading);
    }

    @Override
    public int getItemCount() {
        return sensors.size();
    }

    public void setSensors(List<SensorConfigEntity> sensors) {
        this.sensors = sensors;
        notifyDataSetChanged();
    }

    public void setReadings(List<TemperatureLogEntity> readingsList) {
        readings.clear();
        if (readingsList != null) {
            for (TemperatureLogEntity r : readingsList) {
                readings.put(r.sensorId, r);
            }
        }
        notifyDataSetChanged();
    }

    public void updateReading(long sensorId, double temperature) {
        TemperatureLogEntity r = readings.get(sensorId);
        if (r != null) {
            r.temperature = temperature;
        }
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSensorCardBinding binding;

        ViewHolder(ItemSensorCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SensorConfigEntity sensor, TemperatureLogEntity reading) {
            binding.sensorName.setText(sensor.sensorName);

            // On/off switch
            binding.switchSensor.setOnCheckedChangeListener(null);
            binding.switchSensor.setChecked(sensor.isActive);
            binding.switchSensor.setOnCheckedChangeListener((btn, checked) -> {
                if (toggleListener != null) {
                    toggleListener.onSensorToggle(sensor, checked);
                }
            });

            // Status dot and text
            if (sensor.isActive) {
                binding.statusDot.setBackgroundResource(com.thermoguard.app.R.drawable.bg_status_online);
                binding.statusText.setText("在线");
                binding.statusText.setTextColor(0xFF00D4AA);
            } else {
                binding.statusDot.setBackgroundResource(com.thermoguard.app.R.drawable.bg_status_offline);
                binding.statusText.setText("离线");
                binding.statusText.setTextColor(0xFF8B949E);
            }

            // Temperature display
            double temp = reading != null ? reading.temperature : 0;
            if (sensor.isActive && reading != null) {
                binding.temperatureText.setValue((float) temp);
                binding.temperatureText.setText(String.format("%.1f", temp));
            } else if (!sensor.isActive) {
                binding.temperatureText.setText("--.-");
                binding.temperatureText.setTextColor(0xFF8B949E);
            } else {
                binding.temperatureText.setText("--.-");
                binding.temperatureText.setTextColor(0xFF00D4AA);
            }

            // Alert status color — 直接从 SharedPrefs 读取阈值，与告警系统同一数据源
            if (sensor.isActive && reading != null && prefs != null) {
                double high = prefs.getDefaultHighThreshold();
                double low = prefs.getDefaultLowThreshold();
                int alertLevel = evaluateAlertLevel(temp, high, low);
                int color;
                if (alertLevel == 3 || alertLevel == 2) {
                    color = 0xFFFF4444; // EMERGENCY / CRITICAL — 红色
                } else if (alertLevel == 1) {
                    color = 0xFFFF6B35; // WARNING — 橙色
                } else {
                    color = 0xFF00D4AA; // NORMAL — 青色
                }
                binding.temperatureText.setTextColor(color);
                if (alertLevel > 0) {
                    binding.sensorCardRoot.setStrokeWidth(2);
                    binding.sensorCardRoot.setStrokeColor(color);
                } else {
                    binding.sensorCardRoot.setStrokeWidth(0);
                }
            } else if (!sensor.isActive) {
                binding.sensorCardRoot.setStrokeWidth(0);
                binding.temperatureText.setTextColor(0xFF8B949E);
            }

            binding.signalText.setText(reading != null
                    ? "信号 " + reading.signalStrength + "dB"
                    : "无信号");

            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onSensorClick(sensor);
            });
        }

        private int evaluateAlertLevel(double temp, double high, double low) {
            if (temp > high * 1.10) return 3;   // EMERGENCY
            if (temp >= high) return 2;         // CRITICAL
            if (temp >= high * 0.90) return 1;  // WARNING
            if (temp < low) return 2;           // 低温告警 = CRITICAL
            return 0;                           // NORMAL
        }
    }
}
