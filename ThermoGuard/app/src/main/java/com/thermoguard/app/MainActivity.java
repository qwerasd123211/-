package com.thermoguard.app;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.IntentFilter;
import android.net.Uri;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import android.os.Handler;
import android.os.Looper;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.thermoguard.app.databinding.ActivityMainBinding;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.thermoguard.app.service.TempMonitorService;
import com.thermoguard.app.service.VoiceFloatService;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private ActivityMainBinding binding;
    private NavController navController;
    private static WeakReference<MainActivity> instanceRef;
    private TextToSpeech tts;
    private final int REQ_SPEECH = 4001;

    private final BroadcastReceiver voiceTapReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context ctx, Intent i) {
            // 检查录音权限
            if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(MainActivity.this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, 1002);
                Toast.makeText(MainActivity.this, "请先授予麦克风权限", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent speech = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            speech.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            speech.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            speech.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-CN");
            speech.putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出指令，如：打开设置、查看历史");
            speech.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            try {
                startActivityForResult(speech, REQ_SPEECH);
            } catch (Exception e) {
                Log.e(TAG, "语音识别启动失败", e);
                Toast.makeText(MainActivity.this, "语音识别不可用，请安装语音服务", Toast.LENGTH_LONG).show();
            }
        }
    };

    public static void showAlertDialog(String title, String message) {
        MainActivity activity = instanceRef != null ? instanceRef.get() : null;
        if (activity == null || activity.isFinishing()) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            new MaterialAlertDialogBuilder(activity)
                .setTitle(title).setMessage(message).setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("处理", (d, w) -> com.thermoguard.app.service.AlertNotificationService.stopSound())
                .setNegativeButton("忽略", null).show();
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        instanceRef = new WeakReference<>(this);

        // 初始化TTS
        tts = new TextToSpeech(this, s -> { if (s == TextToSpeech.SUCCESS) tts.setLanguage(Locale.CHINESE); });

        // 注册语音悬浮球点击广播
        LocalBroadcastManager.getInstance(this).registerReceiver(voiceTapReceiver,
                new IntentFilter(VoiceFloatService.ACTION_VOICE_TAP));

        // Android 13+ 通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
            }
        }

        // 录音权限（语音识别必需）
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, 1002);
        }

        // 悬浮窗权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(this)) {
            startActivityForResult(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())), 2001);
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        navController = navHost.getNavController();

        BottomNavigationView bottomNav = binding.bottomNavigation;
        NavigationUI.setupWithNavController(bottomNav, navController);

        setSupportActionBar(binding.toolbar);
        binding.toolbar.inflateMenu(R.menu.toolbar_menu);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_user_center) {
                navController.navigate(R.id.action_global_userCenterFragment);
                return true;
            }
            return false;
        });

        setupFloatingBubble();

        navController.addOnDestinationChangedListener((ctrl, dest, args) -> {
            int id = dest.getId();
            if (id == R.id.chatFragment || id == R.id.loginFragment || id == R.id.userCenterFragment) {
                bottomNav.setVisibility(View.GONE);
                binding.chatBubble.setVisibility(View.GONE);
            } else {
                bottomNav.setVisibility(View.VISIBLE);
                binding.chatBubble.setVisibility(View.VISIBLE);
            }
        });

        // 语音浮窗服务
        handleVoiceNavigationIntent(getIntent());

        // 监控服务在登录成功后由 LoginFragment 启动
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleVoiceNavigationIntent(intent);
    }

    private void handleVoiceNavigationIntent(Intent intent) {
        if (intent == null) return;
        String target = intent.getStringExtra("navigate_to");
        if (target == null) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                if (navController == null) return;
                switch (target) {
                    case "login": navController.navigate(R.id.loginFragment); break;
                    case "userCenter": navController.navigate(R.id.action_global_userCenterFragment); break;
                    case "settings": ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.settingsFragment); break;
                    case "alerts": ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.alertFragment); break;
                    case "history": ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.historyFragment); break;
                    case "chat": navController.navigate(R.id.action_dashboardFragment_to_chatFragment); break;
                    case "dashboard": ((BottomNavigationView)findViewById(R.id.bottom_navigation)).setSelectedItemId(R.id.dashboardFragment); break;
                }
            } catch (Exception e) {
                Log.e(TAG, "语音导航失败", e);
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SPEECH && resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                String spoken = matches.get(0);
                Log.d(TAG, "语音识别: " + spoken);
                String cmd = VoiceFloatService.matchCommand(spoken);
                if (cmd != null) {
                    String resp = VoiceFloatService.getResponse(cmd);
                    if (resp != null) speak(resp);
                    if ("mute".equals(cmd) || "unmute".equals(cmd)) return;
                    handleVoiceNavigationIntent(new Intent().putExtra("navigate_to", cmd));
                } else if (spoken.length() > 2) {
                    speak("没有这个功能");
                }
            }
        }
    }

    private void speak(String text) {
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_main");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(voiceTapReceiver);
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }

    private void setupFloatingBubble() {
        binding.chatBubble.post(() ->
            binding.chatBubble.setScreenSize(
                    binding.getRoot().getWidth(),
                    binding.getRoot().getHeight()));
        binding.chatBubble.setOnClickListener(v -> {
            if (navController.getCurrentDestination() != null
                    && navController.getCurrentDestination().getId() != R.id.chatFragment) {
                navController.navigate(R.id.action_dashboardFragment_to_chatFragment);
            }
        });
    }
}
