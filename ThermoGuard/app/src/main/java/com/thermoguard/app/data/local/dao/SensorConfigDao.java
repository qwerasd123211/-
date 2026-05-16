package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.SensorConfigEntity;

import java.util.List;

@Dao
public interface SensorConfigDao {
    @Query("SELECT * FROM sensor_config ORDER BY id")
    LiveData<List<SensorConfigEntity>> getAllSensors();

    @Query("SELECT * FROM sensor_config WHERE id = :sensorId")
    LiveData<SensorConfigEntity> getSensorById(long sensorId);

    @Query("SELECT * FROM sensor_config WHERE is_active = 1")
    LiveData<List<SensorConfigEntity>> getActiveSensors();

    @Query("SELECT * FROM sensor_config WHERE is_active = 1")
    List<SensorConfigEntity> getActiveSensorsSync();

    @Query("SELECT * FROM sensor_config WHERE sensor_name = :name LIMIT 1")
    SensorConfigEntity getSensorByName(String name);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrUpdate(SensorConfigEntity sensor);

    @Query("UPDATE sensor_config SET high_threshold = :th, low_threshold = :tl WHERE id = :sensorId")
    void updateThresholds(long sensorId, double th, double tl);

    @Query("UPDATE sensor_config SET is_active = :active WHERE id = :sensorId")
    void setActive(long sensorId, boolean active);

    @Query("DELETE FROM sensor_config WHERE sensor_name = :name")
    void deleteByName(String name);

    @Query("SELECT id FROM sensor_config WHERE is_active = 1 ORDER BY id")
    LiveData<List<Long>> getActiveSensorIds();

    @Query("UPDATE sensor_config SET high_threshold = :h, low_threshold = :l")
    void updateAllThresholds(double h, double l);

    @Query("UPDATE sensor_config SET is_active = :active")
    void setAllActive(boolean active);

    @Delete
    void delete(SensorConfigEntity sensor);
}
