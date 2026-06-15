package com.thermoguard.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import java.util.List;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.thermoguard.app.MainActivity;
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.mock.MockDataGenerator;
import com.thermoguard.app.repository.AlertRepository;
import com.thermoguard.app.service.AlertNotificationService;
import com.thermoguard.app.util.Constants;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class TempMonitorService extends Service {

    private static final String TAG = "TempMonitorService";

    @Inject MockDataGenerator mockGenerator;
    @Inject AlertRepository alertRepo;
    @Inject com.thermoguard.app.data.remote.SyncManager syncManager;

    public static void startIfNeeded(Context context) {
        Intent intent = new Intent(context, TempMonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stop(Context context) {
        Intent intent = new Intent(context, TempMonitorService.class);
        context.stopService(intent);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(Constants.NOTIFICATION_ID_MONITOR, buildNotification());

        mockGenerator.setOnAlertListener((alert, sensor) -> {
            alertRepo.insertAlert(alert);
            AlertNotificationService.show(this, alert, sensor);
            // 弹窗预警
            String title = alert.alertType.equals("high_temp") ? "高温告警" : "低温告警";
            String msg = sensor.sensorName + ": " + String.format("%.1f", alert.currentTemp) + "°C\n"
                    + "阈值: " + String.format("%.1f", alert.thresholdTemp) + "°C\n"
                    + "超阈值: " + (alert.currentTemp > alert.thresholdTemp ? "+" : "")
                    + String.format("%.1f", alert.currentTemp - alert.thresholdTemp) + "°C";
            com.thermoguard.app.MainActivity.showAlertDialog(title, msg);
        });

        mockGenerator.start();
        startDataSync();
        Log.d(TAG, "TempMonitorService started");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        mockGenerator.stop();
        Log.d(TAG, "TempMonitorService stopped");
        super.onDestroy();
    }

    private void startDataSync() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(30000); // sync every 30 seconds
                    List<com.thermoguard.app.data.local.entity.TemperatureLogEntity> recent =
                            mockGenerator.getLastReadings();
                    if (recent != null && !recent.isEmpty()) {
                        syncManager.uploadReadings(recent);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Sync error", e);
                }
            }
        }).start();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    Constants.NOTIFICATION_CHANNEL_MONITOR,
                    getString(R.string.service_channel_monitor),
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Persistent notification for temperature monitoring");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_MONITOR)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.monitor_active))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .setContentIntent(pendingIntent)
                .build();
    }
}
