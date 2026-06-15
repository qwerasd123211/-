package com.thermoguard.app.service;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 语音导航器 —— 喊"你好温控"唤醒，说指令即可跳转页面
 */
public class VoiceNavigator {
    private static final String TAG = "VoiceNavigator";

    private final Context context;
    private final NavigationCallback callback;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean isListening;
    private boolean isInitialized;

    /** 导航回调：语音匹配成功后调用对应动作 */
    public interface NavigationCallback {
        void onNavigate(String target);
    }

    /** 语音命令映射 —— 关键词 → 目标页面 */
    private static final LinkedHashMap<String, String> COMMANDS = new LinkedHashMap<>();
    static {
        COMMANDS.put("退出登录", "login");
        COMMANDS.put("用户中心", "userCenter");
        COMMANDS.put("设置", "settings");
        COMMANDS.put("告警", "alerts");
        COMMANDS.put("告警中心", "alerts");
        COMMANDS.put("历史", "history");
        COMMANDS.put("历史数据", "history");
        COMMANDS.put("历史记录", "history");
        COMMANDS.put("AI", "chat");
        COMMANDS.put("助手", "chat");
        COMMANDS.put("人工智能", "chat");
        COMMANDS.put("仪表盘", "dashboard");
        COMMANDS.put("首页", "dashboard");
        COMMANDS.put("主页", "dashboard");
        COMMANDS.put("场景", "scenario");
        COMMANDS.put("关闭声音", "mute");
        COMMANDS.put("静音", "mute");
        COMMANDS.put("打开声音", "unmute");
    }

    public VoiceNavigator(Context context, NavigationCallback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
    }

    /** 初始化语音识别和TTS */
    public void initialize() {
        if (isInitialized) return;

        recognizer = SpeechRecognizer.createSpeechRecognizer(context);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { Log.d(TAG, "准备就绪"); }
            @Override public void onBeginningOfSpeech() { Log.d(TAG, "开始说话"); }
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { Log.d(TAG, "说话结束"); }
            @Override public void onError(int error) {
                isListening = false;
                String msg = getErrorMsg(error);
                Log.e(TAG, "识别错误: " + msg);
                speak("请再说一次");
            }
            @Override
            public void onResults(Bundle results) {
                isListening = false;
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String spoken = matches.get(0);
                    Log.d(TAG, "识别结果: " + spoken);
                    processCommand(spoken);
                }
            }
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.CHINESE);
                Log.d(TAG, "TTS初始化成功");
            }
        });

        isInitialized = true;
        Log.d(TAG, "语音导航器已初始化");
    }

    /** 开始语音识别 */
    public void startListening() {
        if (!isInitialized) initialize();
        if (isListening) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000);

        recognizer.startListening(intent);
        isListening = true;
        Log.d(TAG, "开始语音识别");
    }

    /** 停止语音识别 */
    public void stopListening() {
        if (recognizer != null && isListening) {
            recognizer.stopListening();
            isListening = false;
        }
    }

    /** 播报文字 */
    public void speak(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_nav");
        }
    }

    /** 处理识别到的语音命令 */
    private void processCommand(String spoken) {
        // 唤醒词检测
        if (spoken.contains("你好温控") || spoken.contains("在吗") || spoken.contains("温控卫士")) {
            speak("我在");
            return;
        }

        // 命令匹配
        for (Map.Entry<String, String> entry : COMMANDS.entrySet()) {
            if (spoken.contains(entry.getKey())) {
                String target = entry.getValue();
                String response;

                switch (target) {
                    case "login":     response = "好的，正在退出登录"; break;
                    case "userCenter": response = "打开用户中心"; break;
                    case "settings":   response = "打开设置页面"; break;
                    case "alerts":     response = "打开告警中心"; break;
                    case "history":    response = "打开历史数据"; break;
                    case "chat":       response = "打开AI助手"; break;
                    case "dashboard":  response = "返回仪表盘"; break;
                    case "scenario":   response = "打开场景管理"; break;
                    case "mute":       response = "已关闭告警声音"; AlertNotificationService.stopSound(); break;
                    case "unmute":     response = "告警声音已开启"; break;
                    default:           response = "好的";
                }

                speak(response);
                if (callback != null) {
                    callback.onNavigate(target);
                }
                return;
            }
        }

        // 未匹配到命令
        speak("没有这个功能，请再说一次");
    }

    /** 释放资源 */
    public void destroy() {
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        isInitialized = false;
    }

    public boolean isListening() { return isListening; }

    private String getErrorMsg(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO: return "音频错误";
            case SpeechRecognizer.ERROR_CLIENT: return "客户端错误";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "权限不足";
            case SpeechRecognizer.ERROR_NETWORK: return "网络错误";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "网络超时";
            case SpeechRecognizer.ERROR_NO_MATCH: return "无匹配结果";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "识别器繁忙";
            case SpeechRecognizer.ERROR_SERVER: return "服务器错误";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "语音超时";
            default: return "未知错误(" + error + ")";
        }
    }
}
