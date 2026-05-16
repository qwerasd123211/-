package com.thermoguard.app.util;

import com.thermoguard.app.data.local.entity.SensorConfigEntity;

public final class AlertLevelCalculator {
    private AlertLevelCalculator() {}

    public static final int LEVEL_NORMAL = 0;
    public static final int LEVEL_WARNING = 1;
    public static final int LEVEL_CRITICAL = 2;
    public static final int LEVEL_EMERGENCY = 3;

    public static class AlertEvaluation {
        public final int level;
        public final String alertType;

        public AlertEvaluation(int level, String alertType) {
            this.level = level;
            this.alertType = alertType;
        }
    }

    public static AlertEvaluation evaluate(SensorConfigEntity sensor, double currentTemp) {
        double high = sensor.highThreshold;
        double low = sensor.lowThreshold;

        if (currentTemp > high * 1.10) {
            return new AlertEvaluation(LEVEL_EMERGENCY, "high_temp");
        }
        if (currentTemp >= high) {
            return new AlertEvaluation(LEVEL_CRITICAL, "high_temp");
        }
        if (currentTemp >= high * 0.90) {
            return new AlertEvaluation(LEVEL_WARNING, "high_temp");
        }
        if (currentTemp < low) {
            return new AlertEvaluation(LEVEL_CRITICAL, "low_temp");
        }
        return new AlertEvaluation(LEVEL_NORMAL, null);
    }

    public static String levelToString(int level) {
        switch (level) {
            case LEVEL_WARNING: return "warning";
            case LEVEL_CRITICAL: return "critical";
            case LEVEL_EMERGENCY: return "emergency";
            default: return "normal";
        }
    }

    public static int getStatusColor(int level) {
        switch (level) {
            case LEVEL_EMERGENCY:
            case LEVEL_CRITICAL:
                return 0xFFFF4444;
            case LEVEL_WARNING:
                return 0xFFFF6B35;
            default:
                return 0xFF00D4AA;
        }
    }
}
