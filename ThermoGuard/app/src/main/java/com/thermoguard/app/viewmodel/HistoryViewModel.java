package com.thermoguard.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.repository.SensorRepository;
import com.thermoguard.app.repository.TemperatureRepository;
import com.thermoguard.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class HistoryViewModel extends ViewModel {

    private final TemperatureRepository tempRepo;
    private final SensorRepository sensorRepo;

    private final MutableLiveData<Long> startTime = new MutableLiveData<>();
    private final MutableLiveData<Long> endTime = new MutableLiveData<>();
    private final MutableLiveData<List<Long>> selectedSensorIds = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);

    @Inject
    public HistoryViewModel(TemperatureRepository tempRepo, SensorRepository sensorRepo) {
        this.tempRepo = tempRepo;
        this.sensorRepo = sensorRepo;

        long[] range = DateUtils.getTimeRange("today");
        startTime.setValue(range[0]);
        endTime.setValue(range[1]);
    }

    public LiveData<List<com.thermoguard.app.data.local.entity.SensorConfigEntity>> getActiveSensors() {
        return sensorRepo.getActiveSensors();
    }

    public LiveData<List<Long>> getActiveSensorIds() {
        return sensorRepo.getActiveSensorIds();
    }

    public LiveData<List<TemperatureLogEntity>> getChartData(long sensorId, long from, long to) {
        return tempRepo.getHistory(sensorId, from, to);
    }

    public LiveData<List<TemperatureLogEntity>> getMultiSensorChartData(List<Long> sensorIds, long from, long to) {
        return tempRepo.getMultiSensorHistory(sensorIds, from, to);
    }

    public List<TemperatureLogEntity> getMultiSensorChartDataSync(List<Long> sensorIds, long from, long to) {
        return tempRepo.getMultiSensorHistorySync(sensorIds, from, to);
    }

    public LiveData<Double> getMaxTemp(long sensorId, long from, long to) {
        return tempRepo.getMaxTemp(sensorId, from, to);
    }

    public LiveData<Double> getMinTemp(long sensorId, long from, long to) {
        return tempRepo.getMinTemp(sensorId, from, to);
    }

    public LiveData<Double> getAvgTemp(long sensorId, long from, long to) {
        return tempRepo.getAvgTemp(sensorId, from, to);
    }

    public void setTimeRange(String range) {
        long[] times = DateUtils.getTimeRange(range);
        startTime.setValue(times[0]);
        endTime.setValue(times[1]);
    }

    public void setCustomTimeRange(long from, long to) {
        startTime.setValue(from);
        endTime.setValue(to);
    }

    public void setSelectedSensorIds(List<Long> ids) {
        selectedSensorIds.setValue(ids);
    }

    public LiveData<Long> getStartTime() { return startTime; }
    public LiveData<Long> getEndTime() { return endTime; }
    public LiveData<List<Long>> getSelectedSensorIds() { return selectedSensorIds; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }

    public void setLoading(boolean loading) {
        isLoading.setValue(loading);
    }
}
