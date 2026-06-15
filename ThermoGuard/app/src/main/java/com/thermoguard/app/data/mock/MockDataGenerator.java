package com.thermoguard.app.data.mock;

import android.util.Log;

import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.util.AlertLevelCalculator;
import com.thermoguard.app.util.Constants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MockDataGenerator {
    private static final String TAG = "MockDataGenerator";

    private final TemperatureLogDao tempDao;
    private final SensorConfigDao sensorDao;
    private final SharedPrefsManager prefsManager;
    private final List<SensorState> simulatedSensors = new ArrayList<>();
    private final Random random = new Random();
    private ScheduledExecutorService scheduler;
    private double timeSeconds = 0;
    private OnAlertListener alertListener;
    private MockDataSource mockDataSource;
    private final Map<Long, Long> lastAlertTime = new HashMap<>();
    private static final long DEDUP_WINDOW_MS = 2 * 60 * 1000; // 2 min dedup
    private int alertCount = 0;
    private boolean firstTickDone = false;

    public interface OnAlertListener {
        void onAlert(AlertLogEntity alert, SensorConfigEntity sensor);
    }

    public void setMockDataSource(MockDataSource ds) {
        this.mockDataSource = ds;
    }

    public List<TemperatureLogEntity> getLastReadings() {
        return tempDao.getLatestReadingsForAllSensors();
    }

    private int evaluateAlert(double temp, double highThreshold, double lowThreshold) {
        if (temp > highThreshold * 1.10) return AlertLevelCalculator.LEVEL_EMERGENCY;
        if (temp >= highThreshold) return AlertLevelCalculator.LEVEL_CRITICAL;
        if (temp >= highThreshold * 0.90) return AlertLevelCalculator.LEVEL_WARNING;
        if (temp < lowThreshold) return AlertLevelCalculator.LEVEL_CRITICAL;
        return AlertLevelCalculator.LEVEL_NORMAL;
    }

    private SensorConfigEntity getSensorConfigForAlert(SensorState state) {
        SensorConfigEntity entity = new SensorConfigEntity();
        entity.id = state.id;
        entity.sensorName = state.name;
        entity.location = state.location;
        entity.highThreshold = state.highThreshold;
        entity.lowThreshold = state.lowThreshold;
        entity.isActive = state.isOnline;
        return entity;
    }

    private boolean isInDndPeriod() {
        if (!prefsManager.isDndEnabled()) return false;
        int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        int start = prefsManager.getDndStartHour();
        int end = prefsManager.getDndEndHour();
        if (start < end) return hour >= start && hour < end;
        return hour >= start || hour < end; // overnight DND
    }

    private static class SensorState {
        long id;
        String name;
        String location;
        double baseTemp;
        double amplitude;
        double periodSeconds;
        double randomWalkOffset = 0;
        double currentTemp;
        double currentHumidity;
        double currentBattery = 100.0;
        int currentSignal = -45;
        boolean isOnline = true;
        double highThreshold = 35.0;
        double lowThreshold = 5.0;

        SensorState(String name, String location, double base, double amp, double period) {
            this.name = name;
            this.location = location;
            this.baseTemp = base;
            this.amplitude = amp;
            this.periodSeconds = period;
            this.currentTemp = base;
        }
    }

    public MockDataGenerator(TemperatureLogDao tempDao, SensorConfigDao sensorDao,
                             SharedPrefsManager prefsManager) {
        this.tempDao = tempDao;
        this.sensorDao = sensorDao;
        this.prefsManager = prefsManager;

        simulatedSensors.add(new SensorState("客厅", "客厅", 26.0, 3.0, 180.0));
        simulatedSensors.add(new SensorState("卧室", "卧室", 24.0, 2.0, 240.0));
        simulatedSensors.add(new SensorState("厨房", "厨房", 30.0, 6.0, 120.0));
        simulatedSensors.add(new SensorState("仓库", "仓库", 20.0, 1.5, 300.0));
    }

    public void setOnAlertListener(OnAlertListener listener) {
        this.alertListener = listener;
    }

    /** 动态添加新传感器 —— 会同时写入数据库和模拟列表 */
    public SensorState addSensor(String name, String location) {
        SensorState state = new SensorState(name, location,
                20 + Math.random() * 15,  // base: 20-35°C
                1.0 + Math.random() * 3.0, // amplitude: 1-4°C
                150 + Math.random() * 200   // period: 150-350s
        );
        // 写入 Room 数据库
        SensorConfigEntity entity = new SensorConfigEntity();
        entity.sensorName = name;
        entity.sensorType = "temperature";
        entity.location = location;
        entity.isActive = true;
        entity.highThreshold = 35.0;
        entity.lowThreshold = 5.0;
        entity.createdAt = System.currentTimeMillis();
        state.id = sensorDao.insertOrUpdate(entity);
        // 加入模拟列表
        simulatedSensors.add(state);
        Log.d(TAG, "新传感器已添加: " + name + " (id=" + state.id + ")");
        return state;
    }

    public void start() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.execute(() -> {
            ensureSensorsInDatabase();
            prePopulateHistoricalData();
        });
        scheduler.scheduleAtFixedRate(this::tick, 0, Constants.REFRESH_INTERVAL_MS, TimeUnit.MILLISECONDS);
        Log.d(TAG, "Mock data generation started");
    }

    public void stop() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            Log.d(TAG, "Mock data generation stopped");
        }
    }

    public List<SensorState> getSensorStates() {
        return simulatedSensors;
    }

    private void ensureSensorsInDatabase() {
        // Delete old English-named sensors
        sensorDao.deleteByName("Living Room");
        sensorDao.deleteByName("Bedroom");
        sensorDao.deleteByName("Kitchen");
        sensorDao.deleteByName("Warehouse");

        for (SensorState state : simulatedSensors) {
            SensorConfigEntity existing = sensorDao.getSensorByName(state.name);
            if (existing == null) {
                SensorConfigEntity entity = new SensorConfigEntity();
                entity.sensorName = state.name;
                entity.sensorType = "temperature";
                entity.location = state.location;
                entity.isActive = true;
                entity.highThreshold = 35.0;
                entity.lowThreshold = 5.0;
                entity.createdAt = System.currentTimeMillis();
                state.id = sensorDao.insertOrUpdate(entity);
            } else {
                state.id = existing.id;
            }
        }
    }

    private void prePopulateHistoricalData() {
        if (prefsManager.isDataPrepopulated()) return;

        Log.d(TAG, "Pre-populating 7 days of historical data...");
        long now = System.currentTimeMillis();
        long sevenDaysAgo = now - 7 * 24 * 3600 * 1000L;

        for (SensorState state : simulatedSensors) {
            List<TemperatureLogEntity> batch = new ArrayList<>();
            double walkOffset = 0;
            double sensorPhase = random.nextDouble() * Math.PI * 2;

            for (long t = sevenDaysAgo; t <= now; t += 60000) { // 1 point per minute
                double timeHours = (t - sevenDaysAgo) / 3600000.0;
                double cycle = state.amplitude * Math.sin(timeHours * 2 * Math.PI / (state.periodSeconds / 60.0) + sensorPhase);
                walkOffset += random.nextGaussian() * 0.02;
                walkOffset = Math.max(-1.0, Math.min(1.0, walkOffset));
                double noise = random.nextGaussian() * 0.15;
                double temp = state.baseTemp + cycle + walkOffset + noise;
                temp = Math.max(-20.0, Math.min(80.0, temp));

                TemperatureLogEntity log = new TemperatureLogEntity();
                log.sensorId = state.id;
                log.temperature = temp;
                log.humidity = 45.0 + random.nextGaussian() * 10.0;
                log.batteryLevel = 100.0 - (random.nextDouble() * 5.0);
                log.signalStrength = -45 + random.nextInt(20) - 10;
                log.recordedAt = t;
                batch.add(log);

                if (batch.size() >= 500) {
                    tempDao.insertAll(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                tempDao.insertAll(batch);
            }
        }

        prefsManager.setDataPrepopulated(true);
        Log.d(TAG, "Historical data pre-population complete");
    }

    private void tick() {
        timeSeconds += Constants.REFRESH_INTERVAL_MS / 1000.0;

        // 每次 tick 从 SharedPrefs 读取最新的阈值，确保设置页的修改即时生效
        float globalHigh = prefsManager.getDefaultHighThreshold();
        float globalLow = prefsManager.getDefaultLowThreshold();

        for (SensorState state : simulatedSensors) {
            state.highThreshold = globalHigh;
            state.lowThreshold = globalLow;
            double cycleComponent = state.amplitude * Math.sin(timeSeconds * 2 * Math.PI / state.periodSeconds);
            state.randomWalkOffset += random.nextGaussian() * 0.05;
            state.randomWalkOffset = Math.max(-2.0, Math.min(2.0, state.randomWalkOffset));
            double noise = random.nextGaussian() * 0.15;
            double temp = state.baseTemp + cycleComponent + state.randomWalkOffset + noise;

            // 厨房高温尖峰：15% 概率触发，首次 tick 必定触发用于测试告警
            if ("厨房".equals(state.name)) {
                if (!firstTickDone || random.nextDouble() < 0.15) {
                    temp += 6.0 + random.nextDouble() * 6.0; // +6 to +12
                }
            }

            temp = Math.max(-20.0, Math.min(80.0, temp));
            state.currentTemp = temp;

            state.currentBattery -= 0.01;
            if (state.currentBattery <= 5.0) {
                state.currentBattery = 100.0;
            }

            state.currentSignal = Math.max(-90, Math.min(-30,
                    state.currentSignal + random.nextInt(5) - 2));

            state.currentHumidity = 45.0 + random.nextGaussian() * 5.0;
            state.currentHumidity = Math.max(10.0, Math.min(90.0, state.currentHumidity));

            TemperatureLogEntity log = new TemperatureLogEntity();
            log.sensorId = state.id;
            log.temperature = temp;
            log.humidity = state.currentHumidity;
            log.batteryLevel = state.currentBattery;
            log.signalStrength = state.currentSignal;
            log.recordedAt = System.currentTimeMillis();

            tempDao.insert(log);

            // 直接用 SensorState 中的阈值评估告警，不依赖 DB 查询
            if (alertListener != null) {
                int evalLevel = evaluateAlert(temp, state.highThreshold, state.lowThreshold);
                if (evalLevel > AlertLevelCalculator.LEVEL_NORMAL) {
                    long now = System.currentTimeMillis();

                    // Dedup: skip if same sensor alerted within dedup window
                    Long lastTime = lastAlertTime.get(state.id);
                    if (lastTime != null && (now - lastTime) < DEDUP_WINDOW_MS) {
                        continue;
                    }
                    lastAlertTime.put(state.id, now);

                    // DND check: skip notification during quiet hours
                    if (isInDndPeriod()) {
                        Log.d(TAG, "告警在 DND 时段被抑制: " + state.name);
                        continue;
                    }

                    String alertType = temp < state.lowThreshold ? "low_temp" : "high_temp";

                    AlertLogEntity alert = new AlertLogEntity();
                    alert.sensorId = state.id;
                    alert.alertLevel = AlertLevelCalculator.levelToString(evalLevel);
                    alert.alertType = alertType;
                    alert.currentTemp = temp;
                    alert.thresholdTemp = state.highThreshold;
                    alert.createdAt = now;

                    alertCount++;
                    Log.d(TAG, "告警触发: " + state.name + " temp=" + String.format("%.1f", temp)
                            + " level=" + alert.alertLevel + " count=" + alertCount);
                    alertListener.onAlert(alert, getSensorConfigForAlert(state));
                }
            }
        }

        // Post latest readings to MockDataSource for UI updates
        if (mockDataSource != null) {
            List<TemperatureLogEntity> latestReadings = tempDao.getLatestReadingsForAllSensors();
            mockDataSource.postReadings(latestReadings);
        }

        firstTickDone = true;
    }
}
