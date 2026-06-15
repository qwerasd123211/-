package com.thermoguard.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.repository.AlertRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class AlertViewModel extends ViewModel {

    private final AlertRepository alertRepo;

    @Inject
    public AlertViewModel(AlertRepository alertRepo) {
        this.alertRepo = alertRepo;
    }

    public LiveData<List<AlertLogEntity>> getUnhandledAlerts() {
        return alertRepo.getUnhandledAlerts();
    }

    public LiveData<List<AlertLogEntity>> getHandledAlerts() {
        return alertRepo.getHandledAlerts();
    }

    public LiveData<List<AlertLogEntity>> getRecentAlerts(int limit) {
        return alertRepo.getRecentAlerts(limit);
    }

    public LiveData<Integer> getUnhandledCount() {
        return alertRepo.getUnhandledCount();
    }

    public void handleAlert(long alertId) {
        alertRepo.markAsHandled(alertId, "user");
    }

    public void dismissAlert(long alertId) {
        alertRepo.markAsHandled(alertId, "dismissed");
    }

    public void handleAll() {
        List<AlertLogEntity> alerts = getUnhandledAlerts().getValue();
        if (alerts != null) {
            for (AlertLogEntity a : alerts) {
                alertRepo.markAsHandled(a.id, "batch");
            }
        }
    }
}
