package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.AlertLogEntity;

import java.util.List;

@Dao
public interface AlertLogDao {
    @Query("SELECT * FROM alert_log WHERE is_handled = 0 ORDER BY created_at DESC")
    LiveData<List<AlertLogEntity>> getUnhandledAlerts();

    @Query("SELECT * FROM alert_log ORDER BY created_at DESC LIMIT :limit")
    LiveData<List<AlertLogEntity>> getRecentAlerts(int limit);

    @Query("SELECT * FROM alert_log WHERE created_at BETWEEN :from AND :to ORDER BY created_at DESC")
    LiveData<List<AlertLogEntity>> getAlertsInRange(long from, long to);

    @Insert
    void insert(AlertLogEntity alert);

    @Query("UPDATE alert_log SET is_handled = 1, handled_at = :handledAt, handled_by = :by WHERE id = :alertId")
    void markAsHandled(long alertId, long handledAt, String by);

    @Query("SELECT * FROM alert_log WHERE is_handled = 0 ORDER BY created_at DESC")
    List<AlertLogEntity> getUnhandledAlertsSync();

    @Query("SELECT * FROM alert_log WHERE is_handled = 1 ORDER BY created_at DESC LIMIT 50")
    LiveData<List<AlertLogEntity>> getHandledAlerts();

    @Query("SELECT COUNT(*) FROM alert_log WHERE is_handled = 0")
    LiveData<Integer> getUnhandledCount();
}
