package com.thermoguard.app.repository;

import com.thermoguard.app.data.local.SharedPrefsManager;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class UserPreferencesRepository {
    private final SharedPrefsManager prefs;

    @Inject
    public UserPreferencesRepository(SharedPrefsManager prefs) {
        this.prefs = prefs;
    }

    public boolean isDataPrepopulated() {
        return prefs.isDataPrepopulated();
    }

    public void setDataPrepopulated(boolean value) {
        prefs.setDataPrepopulated(value);
    }

    public float getDefaultHighThreshold() {
        return prefs.getDefaultHighThreshold();
    }

    public void setDefaultHighThreshold(float value) {
        prefs.setDefaultHighThreshold(value);
    }

    public float getDefaultLowThreshold() {
        return prefs.getDefaultLowThreshold();
    }

    public void setDefaultLowThreshold(float value) {
        prefs.setDefaultLowThreshold(value);
    }

    public boolean isAutoRefresh() {
        return prefs.isAutoRefresh();
    }

    public void setAutoRefresh(boolean value) {
        prefs.setAutoRefresh(value);
    }

    public int getRefreshIntervalMs() {
        return prefs.getRefreshIntervalMs();
    }

    public boolean isVibrateAlerts() {
        return prefs.isVibrateAlerts();
    }

    public void setVibrateAlerts(boolean value) {
        prefs.setVibrateAlerts(value);
    }

    public boolean isSoundAlerts() {
        return prefs.isSoundAlerts();
    }

    public void setSoundAlerts(boolean value) {
        prefs.setSoundAlerts(value);
    }

    public String getWeatherApiKey() {
        return prefs.getWeatherApiKey();
    }

    public void setWeatherApiKey(String key) {
        prefs.setWeatherApiKey(key);
    }

    public boolean isDndEnabled() { return prefs.isDndEnabled(); }
    public void setDndEnabled(boolean v) { prefs.setDndEnabled(v); }

    public float getSceneHigh(String s) { return prefs.getSceneHigh(s); }
    public void setSceneHigh(String s, float v) { prefs.setSceneHigh(s, v); }
    public float getSceneLow(String s) { return prefs.getSceneLow(s); }
    public void setSceneLow(String s, float v) { prefs.setSceneLow(s, v); }
}
