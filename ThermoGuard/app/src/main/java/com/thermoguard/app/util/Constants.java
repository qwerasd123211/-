package com.thermoguard.app.util;

public final class Constants {
    private Constants() {}

    public static final int REFRESH_INTERVAL_MS = 2000;

    public static final String NOTIFICATION_CHANNEL_MONITOR = "thermoguard_monitor";
    public static final String NOTIFICATION_CHANNEL_ALERT = "thermoguard_alert";
    public static final int NOTIFICATION_ID_MONITOR = 1001;
    public static final int NOTIFICATION_ID_ALERT_BASE = 2000;

    public static final float DEFAULT_HIGH_THRESHOLD = 35.0f;
    public static final float DEFAULT_LOW_THRESHOLD = 5.0f;

    public static final double MIN_TEMP = -20.0;
    public static final double MAX_TEMP = 80.0;

    public static final int SPARKLINE_POINTS = 8;
}
