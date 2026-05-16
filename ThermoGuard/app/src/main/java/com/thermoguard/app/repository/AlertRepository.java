package com.thermoguard.app.repository;

import androidx.lifecycle.LiveData;

import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.entity.AlertLogEntity;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AlertRepository {
    private final AlertLogDao dao;

    @Inject
    public AlertRepository(AlertLogDao dao) {
        this.dao = dao;
    }

    public LiveData<List<AlertLogEntity>> getUnhandledAlerts() {
        return dao.getUnhandledAlerts();
    }

    public LiveData<List<AlertLogEntity>> getHandledAlerts() {
        return dao.getHandledAlerts();
    }

    public LiveData<List<AlertLogEntity>> getRecentAlerts(int limit) {
        return dao.getRecentAlerts(limit);
    }

    public LiveData<List<AlertLogEntity>> getAlertsInRange(long from, long to) {
        return dao.getAlertsInRange(from, to);
    }

    public void insertAlert(AlertLogEntity alert) {
        dao.insert(alert);
    }

    public void markAsHandled(long alertId, String handledBy) {
        dao.markAsHandled(alertId, System.currentTimeMillis(), handledBy);
    }

    public LiveData<Integer> getUnhandledCount() {
        return dao.getUnhandledCount();
    }
}
