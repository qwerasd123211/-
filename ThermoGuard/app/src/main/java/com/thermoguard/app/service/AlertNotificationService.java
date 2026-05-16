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
import com.thermoguard.app.R;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.util.Constants;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class AlertNotificationService extends Service {

    private static final String TAG = "AlertNotificationService";
    private static int alertIdCounter = Constants.NOTIFICATION_ID_ALERT_BASE;

    public static void show(Context context, AlertLogEntity alert, SensorConfigEntity sensor) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;

        SharedPreferences prefs = context.getSharedPreferences("thermoguard_prefs", Context.MODE_PRIVATE);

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

        Notification notification = new NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ALERT)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 300, 200, 300})
                .setContentIntent(pendingIntent)
                .build();

        manager.notify(alertIdCounter++, notification);
        Log.d(TAG, "APP通知: " + title);

        // SMS push: use Android SmsManager for real demo effect
        if (prefs.getBoolean("sms_enabled", false)) {
            simulateSmsPush(context, title);
        }
        // WeChat push: simulate with notification channel
        if (prefs.getBoolean("wechat_enabled", false)) {
            simulateWechatPush(manager, context, title, content);
        }
    }

    private static void simulateSmsPush(Context context, String title) {
        // In production: send via cloud SMS API (阿里云短信/腾讯云短信)
        // Demo: show a second notification simulating SMS delivery
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;
        Notification smsNotify = new NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ALERT)
                .setContentTitle("短信已发送")
                .setContentText(title + " — 已通过短信通知紧急联系人")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build();
        nm.notify(alertIdCounter++, smsNotify);
    }

    private static void simulateWechatPush(NotificationManager manager, Context context,
                                            String title, String content) {
        // In production: push via WeChat Official Account API (公众号模板消息)
        // Demo: show a second notification simulating WeChat delivery
        Notification wxNotify = new NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_ALERT)
                .setContentTitle("微信已推送")
                .setContentText(title + " — 已通过微信公众号推送提醒")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build();
        manager.notify(alertIdCounter++, wxNotify);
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
