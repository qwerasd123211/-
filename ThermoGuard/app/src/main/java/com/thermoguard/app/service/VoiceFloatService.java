package com.thermoguard.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.thermoguard.app.MainActivity;
import com.thermoguard.app.R;

import java.util.LinkedHashMap;
import java.util.Map;

public class VoiceFloatService extends Service {
    public static final String TAG = "VoiceFloatService";
    public static final String CHANNEL_ID = "voice_float";
    public static final int NOTIFY_ID = 3000;
    public static final String ACTION_VOICE_TAP = "com.thermoguard.VOICE_TAP";

    /** 命令映射（给 MainActivity 用） */
    public static final LinkedHashMap<String, String> COMMANDS = new LinkedHashMap<>();
    static {
        COMMANDS.put("退出登录", "login"); COMMANDS.put("用户中心", "userCenter");
        COMMANDS.put("设置", "settings"); COMMANDS.put("告警", "alerts"); COMMANDS.put("告警中心", "alerts");
        COMMANDS.put("历史", "history"); COMMANDS.put("历史数据", "history");
        COMMANDS.put("AI", "chat"); COMMANDS.put("助手", "chat"); COMMANDS.put("人工智能", "chat");
        COMMANDS.put("仪表盘", "dashboard"); COMMANDS.put("首页", "dashboard"); COMMANDS.put("主页", "dashboard");
        COMMANDS.put("静音", "mute"); COMMANDS.put("关闭声音", "mute"); COMMANDS.put("打开声音", "unmute");
    }

    public static String matchCommand(String spoken) {
        if (spoken.contains("你好温控") || spoken.contains("在吗") || spoken.contains("小温")) return "wake";
        for (Map.Entry<String, String> e : COMMANDS.entrySet()) {
            if (spoken.contains(e.getKey())) return e.getValue();
        }
        return null;
    }

    public static String getResponse(String target) {
        switch (target) {
            case "login": return "好的，正在退出登录";
            case "userCenter": return "打开用户中心";
            case "settings": return "打开设置页面";
            case "alerts": return "打开告警中心";
            case "history": return "打开历史数据";
            case "chat": return "打开AI助手";
            case "dashboard": return "返回仪表盘";
            case "mute": AlertNotificationService.stopSound(); return "已关闭告警声音";
            case "unmute": return "告警声音已开启";
            case "wake": return "我在";
            default: return null;
        }
    }

    public static void start(Context c) { c.startForegroundService(new Intent(c, VoiceFloatService.class)); }
    public static void stop(Context c) { c.stopService(new Intent(c, VoiceFloatService.class)); }

    private WindowManager wm;
    private FrameLayout bubble;
    private ImageView mic;

    @Override public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL_ID, "语音助手", NotificationManager.IMPORTANCE_LOW));
        }
        startForeground(NOTIFY_ID, new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("语音助手运行中").setContentText("点击悬浮球说话")
            .setSmallIcon(R.drawable.ic_mic).setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
            .build());
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        createFloat();
        Log.d(TAG, "启动");
    }

    @Override public int onStartCommand(Intent i, int f, int sId) { return START_STICKY; }
    @Override public void onDestroy() { removeFloat(); Log.d(TAG, "停止"); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }

    private void createFloat() {
        bubble = new FrameLayout(this);
        bubble.setBackgroundResource(R.drawable.bg_voice_bubble);
        mic = new ImageView(this);
        mic.setImageResource(R.drawable.ic_mic);
        mic.setColorFilter(0xFF000000);
        bubble.addView(mic, new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));

        bubble.setOnTouchListener(new View.OnTouchListener() {
            float iX, iY, tX, tY; boolean drag;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        iX = lp.x; iY = lp.y; tX = e.getRawX(); tY = e.getRawY(); drag = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = (int)(iX + e.getRawX() - tX); lp.y = (int)(iY + e.getRawY() - tY);
                        wm.updateViewLayout(bubble, lp);
                        if (Math.abs(e.getRawX()-tX)>10 || Math.abs(e.getRawY()-tY)>10) drag = true;
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!drag) LocalBroadcastManager.getInstance(VoiceFloatService.this).sendBroadcast(new Intent(ACTION_VOICE_TAP));
                        return true;
                }
                return false;
            }
        });

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(dp(60), dp(60),
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = dp(16); p.y = getResources().getConfiguration().screenHeightDp / 2;
        wm.addView(bubble, p);
        lp = p;
    }

    private WindowManager.LayoutParams lp;
    private void removeFloat() { try { if (bubble != null) wm.removeView(bubble); } catch (Exception ignore) {} }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }
    @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); removeFloat(); createFloat(); }
}
