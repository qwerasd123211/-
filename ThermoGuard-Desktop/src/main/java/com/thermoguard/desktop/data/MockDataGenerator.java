package com.thermoguard.desktop.data;

import java.util.*;
import java.util.concurrent.*;

public class MockDataGenerator {
    private final DatabaseHelper db;
    private final List<SensorState> sensors = new ArrayList<>();
    private final Random random = new Random();
    private ScheduledExecutorService scheduler;
    private double timeSeconds = 0;
    private final List<Runnable> tickListeners = new ArrayList<>();

    private static class SensorState {
        long id; String name; double baseTemp, amplitude, period;
        double randomWalkOffset, currentTemp, currentBattery = 100;
        int currentSignal = -45;

        SensorState(String n, double b, double a, double p) {
            name = n; baseTemp = b; amplitude = a; period = p;
        }
    }

    public MockDataGenerator(DatabaseHelper db) { this.db = db; }

    public void start() {
        sensors.add(new SensorState("客厅", 26.0, 3.0, 180));
        sensors.add(new SensorState("卧室", 24.0, 2.0, 240));
        sensors.add(new SensorState("厨房", 30.0, 6.0, 120));
        sensors.add(new SensorState("仓库", 20.0, 1.5, 300));

        // Load sensor IDs from DB
        List<Map<String, Object>> dbSensors = db.query("SELECT id, sensor_name FROM sensor_config");
        for (SensorState s : sensors) {
            for (Map<String, Object> r : dbSensors) {
                if (s.name.equals(r.get("sensor_name"))) s.id = ((Number)r.get("id")).longValue();
            }
        }

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.execute(() -> { prepopulate(); tickListeners.forEach(Runnable::run); });
        scheduler.scheduleAtFixedRate(this::tick, 0, 500, TimeUnit.MILLISECONDS);
    }

    private void prepopulate() {
        long now = System.currentTimeMillis();
        long weekAgo = now - 7L * 86400 * 1000;
        for (long t = weekAgo; t < now; t += 60000) {
            for (SensorState s : sensors) {
                double temp = generateTemp(s, (t - weekAgo) / 1000.0);
                db.insertReading(s.id, temp, 45.0 + random.nextGaussian() * 5, s.currentBattery, s.currentSignal);
            }
        }
    }

    private double generateTemp(SensorState s, double t) {
        double cycle = s.amplitude * Math.sin(t * 2 * Math.PI / s.period);
        s.randomWalkOffset += random.nextGaussian() * 0.05;
        double noise = random.nextGaussian() * 0.15;
        double temp = s.baseTemp + cycle + s.randomWalkOffset + noise;
        if ("厨房".equals(s.name) && random.nextDouble() < 0.03) temp += 3 + random.nextDouble() * 5;
        return Math.max(-20, Math.min(80, temp));
    }

    private void tick() {
        timeSeconds += 0.5;
        for (SensorState s : sensors) {
            s.currentTemp = generateTemp(s, timeSeconds);
            s.currentBattery = Math.max(5, s.currentBattery - 0.01);
            s.currentSignal = Math.max(-90, Math.min(-30, s.currentSignal + random.nextInt(5) - 2));

            db.insertReading(s.id, s.currentTemp, 45 + random.nextGaussian() * 5, s.currentBattery, s.currentSignal);

            // Check alert
            if (s.currentTemp > 35.0) {
                String level = s.currentTemp > 38.5 ? "emergency" : s.currentTemp > 35.0 ? "critical" : "warning";
                db.insertAlert(s.id, level, "high_temp", s.currentTemp, 35.0);
            }
        }
        tickListeners.forEach(Runnable::run);
    }

    public void onTick(Runnable r) { tickListeners.add(r); }
    public List<SensorState> getSensors() { return sensors; }
    public void stop() { if (scheduler != null) scheduler.shutdown(); }
}
