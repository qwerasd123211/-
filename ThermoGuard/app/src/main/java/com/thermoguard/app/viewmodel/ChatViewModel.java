package com.thermoguard.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.thermoguard.app.ai.ChatAssistantEngine;
import com.thermoguard.app.data.local.SharedPrefsManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ChatViewModel extends ViewModel {

    private final ChatAssistantEngine engine;
    private final SharedPrefsManager prefsManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<List<ChatMessage>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public static class ChatMessage {
        public final String content;
        public final boolean isUser;
        public final long timestamp;

        public ChatMessage(String content, boolean isUser) {
            this.content = content;
            this.isUser = isUser;
            this.timestamp = System.currentTimeMillis();
        }
    }

    @Inject
    public ChatViewModel(ChatAssistantEngine engine, SharedPrefsManager prefsManager) {
        this.engine = engine;
        this.prefsManager = prefsManager;

        // Welcome message
        List<ChatMessage> initial = new ArrayList<>();
        initial.add(new ChatMessage(
                "您好！我是 ThermoGuard 智能温控助手。\n\n" +
                "我可以帮您：\n" +
                "• 查询各传感器实时温度\n" +
                "• 分析告警原因和温度趋势\n" +
                "• 提供节能优化建议\n" +
                "• 推荐合适的场景模式\n\n" +
                "请随时向我提问！", false));
        messages.setValue(initial);
    }

    public LiveData<List<ChatMessage>> getMessages() {
        return messages;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void sendMessage(String text) {
        if (text == null || text.trim().isEmpty()) return;

        String userText = text.trim();

        // Add user message
        List<ChatMessage> current = new ArrayList<>(messages.getValue());
        current.add(new ChatMessage(userText, true));
        messages.setValue(current);

        // Check API key
        String apiKey = prefsManager.getApiKey();
        if (apiKey == null || apiKey.trim().isEmpty()) {
            current.add(new ChatMessage(
                    "请先设置 DeepSeek API Key。\n\n" +
                    "获取方式：访问 platform.deepseek.com 注册账号，在 API Keys 页面创建 Key。\n\n" +
                    "请在设置页面中输入您的 Key。", false));
            messages.setValue(current);
            return;
        }

        isLoading.setValue(true);

        executor.execute(() -> {
            try {
                String reply = engine.sendMessage(userText, apiKey);
                List<ChatMessage> updated = new ArrayList<>(messages.getValue());
                updated.add(new ChatMessage(reply, false));
                messages.postValue(updated);
                isLoading.postValue(false);
            } catch (java.io.IOException e) {
                List<ChatMessage> updated = new ArrayList<>(messages.getValue());
                updated.add(new ChatMessage(
                        "网络连接失败，请检查网络后重试。\n\n" +
                        "提示：确保设备已联网，且 API Key 有效。", false));
                messages.postValue(updated);
                isLoading.postValue(false);
                errorMessage.postValue(e.getMessage());
            } catch (Exception e) {
                List<ChatMessage> updated = new ArrayList<>(messages.getValue());
                updated.add(new ChatMessage("抱歉，发生未知错误: " + e.getMessage(), false));
                messages.postValue(updated);
                isLoading.postValue(false);
            }
        });
    }

    public String getApiKey() {
        return prefsManager.getApiKey();
    }

    public void saveApiKey(String key) {
        prefsManager.setApiKey(key);
    }

    public boolean hasApiKey() {
        String key = prefsManager.getApiKey();
        return key != null && !key.trim().isEmpty();
    }

    public void clearMessages() {
        List<ChatMessage> fresh = new ArrayList<>();
        fresh.add(new ChatMessage(
                "对话已清空。有什么可以帮您的？", false));
        messages.setValue(fresh);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown();
    }
}
