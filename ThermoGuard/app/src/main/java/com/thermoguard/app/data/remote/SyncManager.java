package com.thermoguard.app.data.remote;

import android.util.Log;

import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Singleton
public class SyncManager {
    private static final String TAG = "SyncManager";

    private final TemperatureLogDao tempDao;
    private final AlertLogDao alertDao;
    private final SensorConfigDao sensorDao;
    private final SharedPrefsManager prefs;
    private SyncApiService api;
    private String baseUrl;

    @Inject
    public SyncManager(TemperatureLogDao tempDao, AlertLogDao alertDao,
                       SensorConfigDao sensorDao, SharedPrefsManager prefs) {
        this.tempDao = tempDao;
        this.alertDao = alertDao;
        this.sensorDao = sensorDao;
        this.prefs = prefs;
        this.baseUrl = prefs.getServerUrl();
    }

    private SyncApiService getApi() {
        // 懒加载，每次取最新的 token 和 server URL
        String currentUrl = prefs.getServerUrl();
        if (api == null || !currentUrl.equals(baseUrl)) {
            baseUrl = currentUrl;
            String token = prefs.getAuthToken();

            OkHttpClient.Builder builder = new OkHttpClient.Builder()
                    .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS);

            if (token != null && !token.isEmpty()) {
                builder.addInterceptor(new Interceptor() {
                    @Override
                    public okhttp3.Response intercept(Chain chain) throws IOException {
                        Request req = chain.request().newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                        return chain.proceed(req);
                    }
                });
            }

            api = new Retrofit.Builder()
                    .baseUrl(baseUrl + (baseUrl.endsWith("/") ? "" : "/"))
                    .client(builder.build())
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(SyncApiService.class);
        }
        return api;
    }

    /** 登录后调用，确保 API 实例使用最新 token */
    public void onLogin(String token) {
        api = null; // 强制重建，带上新 token
        prefs.setAuthToken(token);
        prefs.setLoggedIn(true);
    }

    /** 退出登录 */
    public void logout() {
        api = null;
        prefs.clearAuth();
    }

    /** Upload local readings to server */
    public boolean uploadReadings(List<TemperatureLogEntity> readings) {
        try {
            List<Map<String, Object>> list = new ArrayList<>();
            for (TemperatureLogEntity r : readings) {
                Map<String, Object> m = new HashMap<>();
                m.put("sensor_id", r.sensorId);
                m.put("temperature", r.temperature);
                m.put("humidity", r.humidity);
                m.put("battery", r.batteryLevel);
                m.put("signal", r.signalStrength);
                m.put("timestamp", r.recordedAt);
                list.add(m);
            }
            Map<String, Object> body = new HashMap<>();
            body.put("readings", list);
            Response<com.google.gson.JsonObject> resp = getApi().uploadBatch(body).execute();
            Log.d(TAG, "Uploaded " + readings.size() + " readings: " + resp.code());
            return resp.isSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Upload failed", e);
            return false;
        }
    }

    /** Pull remote data into local database */
    public int pullHistory(long sensorId, long from, long to) {
        try {
            Response<List<Map<String, Object>>> resp = getApi().getHistory(sensorId, from, to, 5000).execute();
            if (resp.isSuccessful() && resp.body() != null) {
                int count = 0;
                for (Map<String, Object> r : resp.body()) {
                    TemperatureLogEntity entity = new TemperatureLogEntity();
                    entity.sensorId = toLong(r.get("sensor_id"));
                    entity.temperature = toDouble(r.get("temperature"));
                    entity.humidity = r.get("humidity") != null ? toDouble(r.get("humidity")) : null;
                    entity.batteryLevel = r.get("battery_level") != null ? toDouble(r.get("battery_level")) : null;
                    entity.signalStrength = r.get("signal_strength") != null ? toInt(r.get("signal_strength")) : null;
                    entity.recordedAt = toLong(r.getOrDefault("recorded_at", System.currentTimeMillis()));
                    tempDao.insert(entity);
                    count++;
                }
                Log.d(TAG, "Pulled " + count + " records for sensor " + sensorId);
                return count;
            }
        } catch (Exception e) {
            Log.e(TAG, "Pull failed", e);
        }
        return 0;
    }

    /** Sync sensor config to server */
    public boolean syncSensors() {
        try {
            List<SensorConfigEntity> sensors = sensorDao.getActiveSensorsSync();
            Response<List<Map<String, Object>>> resp = getApi().getSensors().execute();
            if (resp.isSuccessful() && resp.body() != null) {
                Log.d(TAG, "Server has " + resp.body().size() + " sensors");
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Sensor sync failed", e);
            return false;
        }
    }

    private long toLong(Object v) {
        if (v instanceof Number) return ((Number) v).longValue();
        return Long.parseLong(String.valueOf(v));
    }
    private double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        return Double.parseDouble(String.valueOf(v));
    }
    private int toInt(Object v) {
        if (v instanceof Number) return ((Number) v).intValue();
        return Integer.parseInt(String.valueOf(v));
    }
}
