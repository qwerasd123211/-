package com.thermoguard.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.mock.MockDataGenerator;
import com.thermoguard.app.data.remote.WeatherManager;
import com.thermoguard.app.repository.AlertRepository;
import com.thermoguard.app.repository.SensorRepository;
import com.thermoguard.app.repository.TemperatureRepository;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class DashboardViewModel extends ViewModel {

    private final SensorRepository sensorRepo;
    private final TemperatureRepository tempRepo;
    private final AlertRepository alertRepo;
    private final WeatherManager weatherManager;
    private final SharedPrefsManager prefs;
    private final MockDataGenerator mockDataGenerator;

    private final MutableLiveData<Boolean> isRefreshing = new MutableLiveData<>(false);
    private final MutableLiveData<String> activeScenario = new MutableLiveData<>("");
    private final MutableLiveData<WeatherManager.WeatherData> weatherData = new MutableLiveData<>();
    private String lastCity = "";

    @Inject
    public DashboardViewModel(SensorRepository sensorRepo,
                               TemperatureRepository tempRepo,
                               AlertRepository alertRepo,
                               WeatherManager weatherManager,
                               SharedPrefsManager prefs,
                               MockDataGenerator mockDataGenerator) {
        this.sensorRepo = sensorRepo;
        this.tempRepo = tempRepo;
        this.alertRepo = alertRepo;
        this.weatherManager = weatherManager;
        this.prefs = prefs;
        this.mockDataGenerator = mockDataGenerator;
    }

    public LiveData<List<SensorConfigEntity>> getSensors() {
        return sensorRepo.getAllSensors();
    }

    public LiveData<List<TemperatureLogEntity>> getLiveReadings() {
        return tempRepo.getLiveReadings();
    }

    public LiveData<Integer> getUnhandledAlertCount() {
        return alertRepo.getUnhandledCount();
    }

    public LiveData<Boolean> getIsRefreshing() {
        return isRefreshing;
    }

    public LiveData<String> getActiveScenario() {
        return activeScenario;
    }

    public void refresh() {
        isRefreshing.setValue(true);
        tempRepo.startMockDataGeneration();
        isRefreshing.postValue(false);
    }

    public void activateScenario(String scenarioName) {
        activeScenario.setValue(scenarioName);
        double high = prefs.getSceneHigh(scenarioName);
        double low = prefs.getSceneLow(scenarioName);
        sensorRepo.updateAllThresholds(high, low);
        // 同步到默认阈值，MockDataGenerator 每次 tick 从此读取
        prefs.setDefaultHighThreshold((float) high);
        prefs.setDefaultLowThreshold((float) low);
    }

    public void fetchWeather(String city) {
        if (city.equals(lastCity)) return;
        lastCity = city;
        new Thread(() -> {
            WeatherManager.WeatherData data = weatherManager.fetchWeather(city);
            weatherData.postValue(data);
        }).start();
    }

    public LiveData<WeatherManager.WeatherData> getWeatherData() {
        return weatherData;
    }

    public void setSensorActive(long sensorId, boolean active) {
        sensorRepo.setActive(sensorId, active);
    }

    public void addSensor(String name, String location) {
        mockDataGenerator.addSensor(name, location);
    }

    public List<TemperatureLogEntity> getLatestReadingsSync() {
        return new ArrayList<>();
    }
}
