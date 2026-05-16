package com.thermoguard.app.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.thermoguard.app.R;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.databinding.ItemSensorCardBinding;

import java.util.ArrayList;
import java.util.List;

public class SensorCardAdapter extends RecyclerView.Adapter<SensorCardAdapter.ViewHolder> {

    private List<SensorConfigEntity> sensors = new ArrayList<>();
    private OnSensorClickListener clickListener;

    public interface OnSensorClickListener {
        void onSensorClick(SensorConfigEntity sensor);
    }

    public SensorCardAdapter(OnSensorClickListener listener) {
        this.clickListener = listener;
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
        holder.bind(sensor);
    }

    @Override
    public int getItemCount() {
        return sensors.size();
    }

    public void setSensors(List<SensorConfigEntity> sensors) {
        this.sensors = sensors;
        notifyDataSetChanged();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemSensorCardBinding binding;

        ViewHolder(ItemSensorCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SensorConfigEntity sensor) {
            binding.sensorName.setText(sensor.sensorName);

            if (sensor.isActive) {
                binding.statusDot.setBackgroundResource(R.drawable.bg_status_online);
                binding.statusText.setText("在线");
                binding.statusText.setTextColor(0xFF00D4AA);
            } else {
                binding.statusDot.setBackgroundResource(R.drawable.bg_status_offline);
                binding.statusText.setText("离线");
                binding.statusText.setTextColor(0xFF8B949E);
            }

            binding.temperatureText.setValue(0);
            binding.temperatureText.setText("--.-");
            binding.temperatureText.setTextColor(
                    sensor.isActive ? 0xFF00D4AA : 0xFF8B949E);

            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onSensorClick(sensor);
            });
        }
    }
}
