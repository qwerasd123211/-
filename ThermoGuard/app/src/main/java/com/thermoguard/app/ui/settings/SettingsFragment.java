package com.thermoguard.app.ui.settings;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.thermoguard.app.R;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.thermoguard.app.databinding.FragmentSettingsBinding;
import com.thermoguard.app.repository.SensorRepository;
import com.thermoguard.app.repository.UserPreferencesRepository;

import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SettingsFragment extends Fragment {

    @Inject SensorRepository sensorRepo;
    @Inject UserPreferencesRepository prefsRepo;

    private FragmentSettingsBinding binding;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        binding = FragmentSettingsBinding.inflate(i, c, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle b) {
        super.onViewCreated(v, b);

        float high = prefsRepo.getDefaultHighThreshold();
        float low = prefsRepo.getDefaultLowThreshold();

        binding.sliderHighThreshold.setValue(high);
        binding.sliderLowThreshold.setValue(low);
        binding.highThresholdValue.setText(String.format(Locale.getDefault(), "%.0f°C", high));
        binding.lowThresholdValue.setText(String.format(Locale.getDefault(), "%.0f°C", low));

        binding.sliderHighThreshold.addOnChangeListener((sl, val, fromUser) -> {
            if (val < binding.sliderLowThreshold.getValue()) {
                binding.sliderHighThreshold.setValue(binding.sliderLowThreshold.getValue() + 1);
                return;
            }
            binding.highThresholdValue.setText(String.format(Locale.getDefault(), "%.0f°C", val));
        });

        binding.sliderLowThreshold.addOnChangeListener((sl, val, fromUser) -> {
            if (val > binding.sliderHighThreshold.getValue()) {
                binding.sliderLowThreshold.setValue(binding.sliderHighThreshold.getValue() - 1);
                return;
            }
            binding.lowThresholdValue.setText(String.format(Locale.getDefault(), "%.0f°C", val));
        });

        binding.switchAutoRefresh.setChecked(prefsRepo.isAutoRefresh());
        binding.switchVibrate.setChecked(prefsRepo.isVibrateAlerts());
        binding.switchSound.setChecked(prefsRepo.isSoundAlerts());
        binding.switchDnd.setChecked(prefsRepo.isDndEnabled());
        binding.switchSms.setChecked(prefsRepo.isSmsEnabled());
        binding.switchWechat.setChecked(prefsRepo.isWechatEnabled());

        binding.switchDnd.setOnCheckedChangeListener((btn, checked) -> prefsRepo.setDndEnabled(checked));
        binding.switchSms.setOnCheckedChangeListener((btn, checked) -> prefsRepo.setSmsEnabled(checked));
        binding.switchWechat.setOnCheckedChangeListener((btn, checked) -> prefsRepo.setWechatEnabled(checked));

        binding.btnSaveThresholds.setOnClickListener(btn -> {
            float h = binding.sliderHighThreshold.getValue();
            float l = binding.sliderLowThreshold.getValue();
            if (h <= l) {
                Toast.makeText(getContext(), "高温阈值必须大于低温阈值", Toast.LENGTH_SHORT).show();
                return;
            }
            new MaterialAlertDialogBuilder(requireContext())
                .setTitle("确认保存")
                .setMessage("确定要将阈值应用到所有设备吗？\n高温: " + String.format("%.0f°C", h) + "\n低温: " + String.format("%.0f°C", l))
                .setPositiveButton("确定", (d, w) -> {
                    sensorRepo.updateThresholds(1L, h, l);
                    sensorRepo.updateThresholds(2L, h, l);
                    sensorRepo.updateThresholds(3L, h, l);
                    sensorRepo.updateThresholds(4L, h, l);
                    Toast.makeText(getContext(), "阈值已保存", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
        });

        binding.switchAutoRefresh.setOnCheckedChangeListener((btn, checked) -> prefsRepo.setAutoRefresh(checked));

        // Load scene thresholds
        binding.editHomeHigh.setText(String.valueOf((int) prefsRepo.getSceneHigh("home")));
        binding.editHomeLow.setText(String.valueOf((int) prefsRepo.getSceneLow("home")));
        binding.editAwayHigh.setText(String.valueOf((int) prefsRepo.getSceneHigh("away")));
        binding.editAwayLow.setText(String.valueOf((int) prefsRepo.getSceneLow("away")));
        binding.editSleepHigh.setText(String.valueOf((int) prefsRepo.getSceneHigh("sleep")));
        binding.editSleepLow.setText(String.valueOf((int) prefsRepo.getSceneLow("sleep")));
        binding.editEcoHigh.setText(String.valueOf((int) prefsRepo.getSceneHigh("eco")));
        binding.editEcoLow.setText(String.valueOf((int) prefsRepo.getSceneLow("eco")));

        binding.btnSaveSceneThresholds.setOnClickListener(btn -> {
            saveSceneThreshold("home", binding.editHomeHigh, binding.editHomeLow);
            saveSceneThreshold("away", binding.editAwayHigh, binding.editAwayLow);
            saveSceneThreshold("sleep", binding.editSleepHigh, binding.editSleepLow);
            saveSceneThreshold("eco", binding.editEcoHigh, binding.editEcoLow);
            Toast.makeText(getContext(), "场景阈值已保存", Toast.LENGTH_SHORT).show();
        });

        binding.btnUserCenter.setOnClickListener(btn ->
            Navigation.findNavController(requireView())
                .navigate(R.id.action_global_userCenterFragment));

        binding.btnFeedback.setOnClickListener(btn -> {
            Intent email = new Intent(Intent.ACTION_SENDTO);
            email.setData(Uri.parse("mailto:1564241278@qq.com"));
            email.putExtra(Intent.EXTRA_SUBJECT, "ThermoGuard 反馈");
            startActivity(email);
        });
    }

    private void saveSceneThreshold(String scene, android.widget.EditText high, android.widget.EditText low) {
        try {
            float h = Float.parseFloat(high.getText().toString());
            float l = Float.parseFloat(low.getText().toString());
            if (h <= l) { Toast.makeText(getContext(), scene + "高阈值须大于低阈值", Toast.LENGTH_SHORT).show(); return; }
            prefsRepo.setSceneHigh(scene, h);
            prefsRepo.setSceneLow(scene, l);
        } catch (NumberFormatException ignored) {}
    }

    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
