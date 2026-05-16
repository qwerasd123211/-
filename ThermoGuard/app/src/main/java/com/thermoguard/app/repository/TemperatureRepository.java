package com.thermoguard.app.repository;

import androidx.lifecycle.LiveData;

import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.data.mock.MockDataSource;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TemperatureRepository {
    private final TemperatureLogDao dao;
    private final MockDataSource mockSource;

    @Inject
    public TemperatureRepository(TemperatureLogDao dao, MockDataSource mockSource) {
        this.dao = dao;
        this.mockSource = mockSource;
    }

    public LiveData<List<TemperatureLogEntity>> getHistory(long sensorId, long from, long to) {
        return dao.getHistory(sensorId, from, to);
    }

    public LiveData<List<TemperatureLogEntity>> getMultiSensorHistory(List<Long> sensorIds, long from, long to) {
        return dao.getMultiSensorHistory(sensorIds, from, to);
    }

    public List<TemperatureLogEntity> getMultiSensorHistorySync(List<Long> sensorIds, long from, long to) {
        return dao.getMultiSensorHistorySync(sensorIds, from, to);
    }

    public LiveData<List<TemperatureLogEntity>> getLatest(long sensorId, int limit) {
        return dao.getLatest(sensorId, limit);
    }

    public LiveData<Double> getMaxTemp(long sensorId, long from, long to) {
        return dao.getMaxTemp(sensorId, from, to);
    }

    public LiveData<Double> getMinTemp(long sensorId, long from, long to) {
        return dao.getMinTemp(sensorId, from, to);
    }

    public LiveData<Double> getAvgTemp(long sensorId, long from, long to) {
        return dao.getAvgTemp(sensorId, from, to);
    }

    public void saveReading(TemperatureLogEntity log) {
        dao.insert(log);
    }

    public void purgeOldData(long beforeTimestamp) {
        dao.purgeOldData(beforeTimestamp);
    }

    public LiveData<List<TemperatureLogEntity>> getLiveReadings() {
        return mockSource.getLiveReadings();
    }

    public void startMockDataGeneration() {
        mockSource.start();
    }

    public void stopMockDataGeneration() {
        mockSource.stop();
    }
}
