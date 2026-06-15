package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.TemperatureLogEntity;

import java.util.List;

@Dao
public interface TemperatureLogDao {
    @Insert
    long insert(TemperatureLogEntity log);

    @Insert
    void insertAll(List<TemperatureLogEntity> logs);

    @Query("SELECT * FROM temperature_log WHERE sensor_id = :sensorId AND recorded_at BETWEEN :from AND :to ORDER BY recorded_at ASC")
    LiveData<List<TemperatureLogEntity>> getHistory(long sensorId, long from, long to);

    @Query("SELECT * FROM temperature_log WHERE sensor_id IN (:sensorIds) AND recorded_at BETWEEN :from AND :to ORDER BY recorded_at ASC")
    LiveData<List<TemperatureLogEntity>> getMultiSensorHistory(List<Long> sensorIds, long from, long to);

    @Query("SELECT * FROM temperature_log WHERE sensor_id IN (:sensorIds) AND recorded_at BETWEEN :from AND :to ORDER BY recorded_at ASC")
    List<TemperatureLogEntity> getMultiSensorHistorySync(List<Long> sensorIds, long from, long to);

    @Query("SELECT * FROM temperature_log WHERE sensor_id = :sensorId ORDER BY recorded_at DESC LIMIT :limit")
    LiveData<List<TemperatureLogEntity>> getLatest(long sensorId, int limit);

    @Query("SELECT * FROM temperature_log WHERE sensor_id = :sensorId ORDER BY recorded_at DESC LIMIT 1")
    TemperatureLogEntity getLatestSync(long sensorId);

    @Query("SELECT * FROM temperature_log WHERE recorded_at = (SELECT MAX(recorded_at) FROM temperature_log WHERE sensor_id = :sensorId) AND sensor_id = :sensorId LIMIT 1")
    TemperatureLogEntity getLatestReadingForSensor(long sensorId);

    @Query("SELECT * FROM temperature_log GROUP BY sensor_id HAVING recorded_at = MAX(recorded_at)")
    List<TemperatureLogEntity> getLatestReadingsForAllSensors();

    @Query("SELECT MAX(temperature) FROM temperature_log WHERE sensor_id = :sensorId AND recorded_at BETWEEN :from AND :to")
    LiveData<Double> getMaxTemp(long sensorId, long from, long to);

    @Query("SELECT MIN(temperature) FROM temperature_log WHERE sensor_id = :sensorId AND recorded_at BETWEEN :from AND :to")
    LiveData<Double> getMinTemp(long sensorId, long from, long to);

    @Query("SELECT AVG(temperature) FROM temperature_log WHERE sensor_id = :sensorId AND recorded_at BETWEEN :from AND :to")
    LiveData<Double> getAvgTemp(long sensorId, long from, long to);

    @Query("DELETE FROM temperature_log WHERE recorded_at < :beforeTimestamp")
    void purgeOldData(long beforeTimestamp);

    @Query("SELECT * FROM temperature_log WHERE sensor_id = :sensorId ORDER BY recorded_at DESC LIMIT :limit")
    List<TemperatureLogEntity> getLatestSyncList(long sensorId, int limit);

    @Query("SELECT COUNT(*) FROM temperature_log")
    int getCount();
}
