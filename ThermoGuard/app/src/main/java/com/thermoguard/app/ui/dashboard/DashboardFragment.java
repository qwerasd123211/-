package com.thermoguard.app.ui.dashboard;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.databinding.FragmentDashboardBinding;
import com.thermoguard.app.ui.adapter.SensorCardAdapter;
import com.thermoguard.app.viewmodel.DashboardViewModel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DashboardFragment extends Fragment {

    @Inject SharedPrefsManager prefs;

    private DashboardViewModel viewModel;
    private FragmentDashboardBinding binding;
    private SensorCardAdapter adapter;
    private MaterialButton activeSceneBtn;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        setupRecyclerView();
        setupSwipeRefresh();
        setupSceneButtons();
        setupAddSensorButton();
        observeData();
    }

    private void setupRecyclerView() {
        adapter = new SensorCardAdapter(
            sensor -> binding.thermometerView.setSensorName(sensor.sensorName),
            (sensor, enabled) -> {
                viewModel.setSensorActive(sensor.id, enabled);
                Toast.makeText(getContext(),
                    sensor.sensorName + (enabled ? " 已开启" : " 已关闭"),
                    Toast.LENGTH_SHORT).show();
            },
            prefs);

        binding.sensorRecycler.setLayoutManager(
                new LinearLayoutManager(getContext(), RecyclerView.HORIZONTAL, false));
        binding.sensorRecycler.setAdapter(adapter);

        int spacing = (int) (8 * getResources().getDisplayMetrics().density);
        binding.sensorRecycler.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull android.graphics.Rect outRect,
                                       @NonNull View view,
                                       @NonNull RecyclerView parent,
                                       @NonNull RecyclerView.State state) {
                outRect.right = spacing;
            }
        });
    }

    private void setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener(() -> {
            viewModel.refresh();
            Toast.makeText(getContext(), "刷新中...", Toast.LENGTH_SHORT).show();
        });
        viewModel.getIsRefreshing().observe(getViewLifecycleOwner(), isRefreshing ->
            binding.swipeRefresh.setRefreshing(isRefreshing != null && isRefreshing));
    }

    private void setupSceneButtons() {
        binding.btnHome.setOnClickListener(v -> activateScene("home", binding.btnHome));
        binding.btnAway.setOnClickListener(v -> activateScene("away", binding.btnAway));
        binding.btnSleep.setOnClickListener(v -> activateScene("sleep", binding.btnSleep));
        binding.btnEco.setOnClickListener(v -> activateScene("eco", binding.btnEco));

        binding.btnHome.setOnLongClickListener(v -> { showSceneEditor("回家"); return true; });
        binding.btnAway.setOnLongClickListener(v -> { showSceneEditor("离家"); return true; });
        binding.btnSleep.setOnLongClickListener(v -> { showSceneEditor("睡眠"); return true; });
        binding.btnEco.setOnLongClickListener(v -> { showSceneEditor("节能"); return true; });
    }

    private void setupAddSensorButton() {
        binding.btnAddSensor.setOnClickListener(v -> {
            android.widget.EditText nameInput = new android.widget.EditText(getContext());
            nameInput.setHint("传感器名称（如：阳台）");
            nameInput.setTextColor(0xFFE6EDF3);
            nameInput.setHintTextColor(0xFF8B949E);
            nameInput.setBackgroundColor(0xFF161B22);
            nameInput.setPadding(32, 24, 32, 24);

            android.widget.EditText locInput = new android.widget.EditText(getContext());
            locInput.setHint("位置（如：阳台）");
            locInput.setTextColor(0xFFE6EDF3);
            locInput.setHintTextColor(0xFF8B949E);
            locInput.setBackgroundColor(0xFF161B22);
            locInput.setPadding(32, 24, 32, 24);
            locInput.setSingleLine();

            android.widget.LinearLayout layout = new android.widget.LinearLayout(getContext());
            layout.setOrientation(android.widget.LinearLayout.VERTICAL);
            layout.addView(nameInput);
            layout.addView(locInput);

            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("添加传感器")
                .setView(layout)
                .setPositiveButton("添加", (d, w) -> {
                    String name = nameInput.getText().toString().trim();
                    String loc = locInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(getContext(), "请输入传感器名称", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (loc.isEmpty()) loc = name;
                    viewModel.addSensor(name, loc);
                    Toast.makeText(getContext(), "传感器 " + name + " 已添加", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
        });
    }

    private void activateScene(String name, MaterialButton btn) {
        viewModel.activateScenario(name);
        if (activeSceneBtn != null) {
            activeSceneBtn.setStrokeWidth(0);
        }
        btn.setStrokeWidth(2);
        btn.setStrokeColor(ColorStateList.valueOf(0xFF00D4AA));
        activeSceneBtn = btn;
        Toast.makeText(getContext(), "已切换到: " + name, Toast.LENGTH_SHORT).show();
    }

    private void showSceneEditor(String sceneName) {
        Toast.makeText(getContext(), "切换到: " + sceneName, Toast.LENGTH_SHORT).show();
    }

    private void showCityDialog() {
        android.widget.EditText input = new android.widget.EditText(getContext());
        input.setHint("输入任意城市名，如：北京、拉萨、乌鲁木齐");
        input.setTextColor(0xFFE6EDF3);
        input.setHintTextColor(0xFF8B949E);
        input.setPadding(32, 24, 32, 24);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("查询城市天气")
            .setMessage("输入中国任意城市名\n支持 20 个热门城市快速查询\n其余城市自动联网搜索")
            .setView(input)
            .setPositiveButton("查询", (d, w) -> {
                String city = input.getText().toString().trim();
                if (!city.isEmpty()) {
                    viewModel.fetchWeather(city);
                    Toast.makeText(getContext(), "正在获取「" + city + "」天气...", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void observeData() {
        // Weather
        binding.weatherCard.setOnClickListener(v -> showCityDialog());
        viewModel.getWeatherData().observe(getViewLifecycleOwner(), w -> {
            if (w != null) {
                if (w.error != null) {
                    binding.weatherTemp.setText("--°");
                    binding.weatherCity.setText("获取失败");
                    binding.weatherDesc.setText(w.error);
                    Toast.makeText(getContext(), w.error, Toast.LENGTH_SHORT).show();
                } else {
                    binding.weatherTemp.setText(String.format(Locale.getDefault(), "%.0f°", w.temperature));
                    binding.weatherCity.setText(w.city);
                    binding.weatherDesc.setText(w.condition
                            + (w.windDesc != null ? " | " + w.windDesc : ""));
                }
            }
        });

        viewModel.getSensors().observe(getViewLifecycleOwner(), sensors -> {
            if (sensors != null && !sensors.isEmpty()) {
                adapter.setSensors(sensors);
                binding.thermometerView.setSensorName(sensors.get(0).sensorName);
                binding.sensorSectionTitle.setText("传感器列表 (" + sensors.size() + " 个设备)");
            } else {
                binding.sensorSectionTitle.setText("传感器列表 (无设备)");
            }
        });

        viewModel.getLiveReadings().observe(getViewLifecycleOwner(), readings -> {
            if (readings != null && !readings.isEmpty()) {
                // Update adapter with all readings for alert color calculation
                adapter.setReadings(readings);

                TemperatureLogEntity latest = readings.get(0);
                binding.thermometerView.setTemperature((float) latest.temperature);

                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                binding.lastUpdateTime.setText("最后更新: " + sdf.format(new Date()));

                // Update sparklines
                for (int i = 0; i < binding.sensorRecycler.getChildCount(); i++) {
                    View child = binding.sensorRecycler.getChildAt(i);
                    com.thermoguard.app.widget.SparkLineView sparkView =
                            child.findViewById(R.id.sparkLine);
                    if (sparkView != null && i < readings.size()) {
                        sparkView.addDataPoint((float) readings.get(i).temperature);
                    }
                }
            }
        });

        // 告警数量徽章
        viewModel.getUnhandledAlertCount().observe(getViewLifecycleOwner(), count -> {
            if (count != null && count > 0) {
                binding.sensorSectionTitle.setText("传感器列表 (" +
                    (adapter.getItemCount()) + " 个设备) ⚠" + count + "条告警");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
