package com.thermoguard.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.SharedPreferences;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.thermoguard.app.MainActivity;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.util.Constants;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AlertNotificationService extends Service {

    private static final String TAG = "AlertNotificationService";
    private static int alertIdCounter = Constants.NOTIFICATION_ID_ALERT_BASE;
    private static final AlertSoundPlayer soundPlayer = new AlertSoundPlayer();

    public static void show(Context context, AlertLogEntity alert, SensorConfigEntity sensor) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;

        SharedPreferences prefs = context.getSharedPreferences("thermoguard_prefs", Context.MODE_PRIVATE);
        boolean soundEnabled = prefs.getBoolean("sound_alerts", true);
        boolean vibrateEnabled = prefs.getBoolean("vibrate_alerts", true);

        createAlertChannel(manager);

        Intent intent = new Intent(context, MainActivity.class);
        intent.putExtra("alert_id", alert.id);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = alert.alertType.equals("high_temp")
                ? "高温告警"
                : "低温告警";
        String content = sensor.sensorName + ": " + String.format("%.1f", alert.currentTemp)
                + "C (阈值: " + String.format("%.1f", alert.thresholdTemp) + "C)";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ALERT)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        if (vibrateEnabled) {
            builder.setVibrate(new long[]{0, 300, 200, 300});
        }

        // 静音按钮的 PendingIntent
        Intent muteIntent = new Intent(context, AlertMuteReceiver.class);
        PendingIntent mutePending = PendingIntent.getBroadcast(
                context, 0, muteIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        builder.addAction(android.R.drawable.ic_media_pause, "静音", mutePending);

        Notification notification = builder.build();

        manager.notify(alertIdCounter++, notification);
        Log.d(TAG, "通知发送: " + title + " | 声音=" + soundEnabled + " 震动=" + vibrateEnabled);

        if (soundEnabled) {
            // 每次新告警重新开始响（start 内部会先 stop 再重新播放）
            soundPlayer.start();
        }
    }

    public static void stopSound() {
        soundPlayer.stop();
    }

    private static void createAlertChannel(NotificationManager manager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = manager.getNotificationChannel(Constants.NOTIFICATION_CHANNEL_ALERT);
            if (channel == null) {
                channel = new NotificationChannel(
                        Constants.NOTIFICATION_CHANNEL_ALERT,
                        "告警通知",
                        NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("温度告警通知");
                channel.enableVibration(true);
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
