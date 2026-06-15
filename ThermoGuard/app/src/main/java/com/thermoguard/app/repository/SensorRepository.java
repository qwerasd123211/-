package com.thermoguard.app.repository;

import androidx.lifecycle.LiveData;

import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class SensorRepository {
    private final SensorConfigDao dao;

    @Inject
    public SensorRepository(SensorConfigDao dao) {
        this.dao = dao;
    }

    public LiveData<List<SensorConfigEntity>> getAllSensors() {
        return dao.getAllSensors();
    }

    public LiveData<List<SensorConfigEntity>> getActiveSensors() {
        return dao.getActiveSensors();
    }

    public LiveData<List<Long>> getActiveSensorIds() {
        return dao.getActiveSensorIds();
    }

    public LiveData<SensorConfigEntity> getSensorById(long sensorId) {
        return dao.getSensorById(sensorId);
    }

    public void updateThresholds(long sensorId, double high, double low) {
        dao.updateThresholds(sensorId, high, low);
    }

    public long insertOrUpdate(SensorConfigEntity sensor) {
        return dao.insertOrUpdate(sensor);
    }

    public void updateAllThresholds(double high, double low) {
        new Thread(() -> dao.updateAllThresholds(high, low)).start();
    }

    public void setAllActive(boolean active) {
        new Thread(() -> dao.setAllActive(active)).start();
    }

    public void setActive(long sensorId, boolean active) {
        dao.setActive(sensorId, active);
    }

    public void delete(SensorConfigEntity sensor) {
        dao.delete(sensor);
    }
}
