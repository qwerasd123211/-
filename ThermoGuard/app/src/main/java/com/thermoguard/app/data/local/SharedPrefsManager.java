package com.thermoguard.app.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class SharedPrefsManager {
    private static final String PREFS_NAME = "thermoguard_prefs";
    private static final String SECURE_PREFS_NAME = "thermoguard_secure";

    // Non-sensitive keys (plain prefs)
    private static final String KEY_PREPOPULATED = "data_prepopulated";
    private static final String KEY_HIGH_THRESHOLD = "default_high_threshold";
    private static final String KEY_LOW_THRESHOLD = "default_low_threshold";
    private static final String KEY_AUTO_REFRESH = "auto_refresh";
    private static final String KEY_REFRESH_INTERVAL = "refresh_interval_ms";
    private static final String KEY_VIBRATE_ALERTS = "vibrate_alerts";
    private static final String KEY_SOUND_ALERTS = "sound_alerts";
    private static final String KEY_DND_ENABLED = "dnd_enabled";
    private static final String KEY_DND_START = "dnd_start";
    private static final String KEY_DND_END = "dnd_end";
    private static final String KEY_SMS_ENABLED = "sms_enabled";
    private static final String KEY_WECHAT_ENABLED = "wechat_enabled";

    // Sensitive keys (encrypted prefs)
    private static final String KEY_API_KEY = "deepseek_api_key";
    private static final String KEY_WEATHER_KEY = "weather_api_key";
    private static final String KEY_LOGGED_IN = "user_logged_in";
    private static final String KEY_USERNAME = "current_username";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_SERVER_URL = "server_url";

    private final SharedPreferences prefs;
    private final SharedPreferences securePrefs;

    @Inject
    public SharedPrefsManager(@ApplicationContext Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        SharedPreferences secure = null;
        try {
            String masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            secure = EncryptedSharedPreferences.create(
                    SECURE_PREFS_NAME, masterKey, context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);
        } catch (Exception e) {
            secure = context.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE);
        }
        this.securePrefs = secure;
    }

    // --- Non-sensitive preferences ---
    public boolean isDataPrepopulated() { return prefs.getBoolean(KEY_PREPOPULATED, false); }
    public void setDataPrepopulated(boolean v) { prefs.edit().putBoolean(KEY_PREPOPULATED, v).apply(); }

    public float getDefaultHighThreshold() { return prefs.getFloat(KEY_HIGH_THRESHOLD, 35.0f); }
    public void setDefaultHighThreshold(float v) { prefs.edit().putFloat(KEY_HIGH_THRESHOLD, v).apply(); }

    public float getDefaultLowThreshold() { return prefs.getFloat(KEY_LOW_THRESHOLD, 5.0f); }
    public void setDefaultLowThreshold(float v) { prefs.edit().putFloat(KEY_LOW_THRESHOLD, v).apply(); }

    public boolean isAutoRefresh() { return prefs.getBoolean(KEY_AUTO_REFRESH, true); }
    public void setAutoRefresh(boolean v) { prefs.edit().putBoolean(KEY_AUTO_REFRESH, v).apply(); }

    public int getRefreshIntervalMs() { return prefs.getInt(KEY_REFRESH_INTERVAL, 500); }
    public void setRefreshIntervalMs(int v) { prefs.edit().putInt(KEY_REFRESH_INTERVAL, v).apply(); }

    public boolean isVibrateAlerts() { return prefs.getBoolean(KEY_VIBRATE_ALERTS, true); }
    public void setVibrateAlerts(boolean v) { prefs.edit().putBoolean(KEY_VIBRATE_ALERTS, v).apply(); }

    public boolean isSoundAlerts() { return prefs.getBoolean(KEY_SOUND_ALERTS, true); }
    public void setSoundAlerts(boolean v) { prefs.edit().putBoolean(KEY_SOUND_ALERTS, v).apply(); }

    public boolean isDndEnabled() { return prefs.getBoolean(KEY_DND_ENABLED, false); }
    public void setDndEnabled(boolean v) { prefs.edit().putBoolean(KEY_DND_ENABLED, v).apply(); }

    public int getDndStartHour() { return prefs.getInt(KEY_DND_START, 22); }
    public void setDndStartHour(int h) { prefs.edit().putInt(KEY_DND_START, h).apply(); }

    public int getDndEndHour() { return prefs.getInt(KEY_DND_END, 7); }
    public void setDndEndHour(int h) { prefs.edit().putInt(KEY_DND_END, h).apply(); }

    public boolean isSmsEnabled() { return prefs.getBoolean(KEY_SMS_ENABLED, false); }
    public void setSmsEnabled(boolean v) { prefs.edit().putBoolean(KEY_SMS_ENABLED, v).apply(); }

    public boolean isWechatEnabled() { return prefs.getBoolean(KEY_WECHAT_ENABLED, false); }
    public void setWechatEnabled(boolean v) { prefs.edit().putBoolean(KEY_WECHAT_ENABLED, v).apply(); }

    // --- Sensitive preferences (encrypted) ---
    // --- Scene thresholds ---
    public float getSceneHigh(String scene) { return prefs.getFloat("scene_" + scene + "_high", defaultSceneHigh(scene)); }
    public void setSceneHigh(String scene, float v) { prefs.edit().putFloat("scene_" + scene + "_high", v).apply(); }
    public float getSceneLow(String scene) { return prefs.getFloat("scene_" + scene + "_low", defaultSceneLow(scene)); }
    public void setSceneLow(String scene, float v) { prefs.edit().putFloat("scene_" + scene + "_low", v).apply(); }

    private float defaultSceneHigh(String s) {
        switch (s) { case "home": return 35f; case "away": return 40f; case "sleep": return 28f; case "eco": return 38f; default: return 35f; }
    }
    private float defaultSceneLow(String s) {
        switch (s) { case "home": return 5f; case "away": return -10f; case "sleep": return 10f; case "eco": return 2f; default: return 5f; }
    }

    public String getApiKey() { return securePrefs.getString(KEY_API_KEY, null); }
    public void setApiKey(String key) { securePrefs.edit().putString(KEY_API_KEY, key).apply(); }

    public String getWeatherApiKey() { return securePrefs.getString(KEY_WEATHER_KEY, null); }
    public void setWeatherApiKey(String key) { securePrefs.edit().putString(KEY_WEATHER_KEY, key).apply(); }

    public boolean isLoggedIn() { return securePrefs.getBoolean(KEY_LOGGED_IN, false); }
    public void setLoggedIn(boolean v) { securePrefs.edit().putBoolean(KEY_LOGGED_IN, v).apply(); }

    public String getUsername() { return securePrefs.getString(KEY_USERNAME, ""); }
    public void setUsername(String username) { securePrefs.edit().putString(KEY_USERNAME, username).apply(); }

    public String getUserPassword(String username) { return securePrefs.getString("pwd_" + username, null); }
    public void saveUser(String username, String password) { securePrefs.edit().putString("pwd_" + username, password).apply(); }

    // --- Auth token for server sync ---
    public String getAuthToken() { return securePrefs.getString(KEY_AUTH_TOKEN, null); }
    public void setAuthToken(String token) { securePrefs.edit().putString(KEY_AUTH_TOKEN, token).apply(); }

    public String getServerUrl() { return prefs.getString(KEY_SERVER_URL, "http://10.0.2.2:3000"); }
    public void setServerUrl(String url) { prefs.edit().putString(KEY_SERVER_URL, url).apply(); }

    public void clearAuth() {
        securePrefs.edit().remove(KEY_AUTH_TOKEN).remove(KEY_LOGGED_IN).remove(KEY_USERNAME).apply();
    }
}
