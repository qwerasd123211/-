package com.thermoguard.app.ai;

import android.util.Log;

import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.data.remote.ChatApiService;
import com.thermoguard.app.data.remote.model.ChatRequest;
import com.thermoguard.app.data.remote.model.ChatResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.inject.Inject;
import javax.inject.Singleton;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Singleton
public class ChatAssistantEngine {
    private static final String TAG = "ChatAssistantEngine";

    private final SensorConfigDao sensorDao;
    private final TemperatureLogDao tempDao;
    private final AlertLogDao alertDao;
    private final OkHttpClient baseHttpClient;
    private final Map<String, ChatApiService> serviceCache = new ConcurrentHashMap<>();

    private static final String SYSTEM_PROMPT = "你是 ThermoGuard 智能温控助手，基于 DeepSeek 大模型。\n" +
            "你的核心职责是帮助用户监控和管理温度系统，但也可以自由回答其他问题。\n" +
            "\n" +
            "温控相关能力：\n" +
            "1. 回答温度查询（如「客厅多少度？」）\n" +
            "2. 分析告警原因（如「为什么厨房告警了？」）\n" +
            "3. 提供节能建议（如「怎么省电？」）\n" +
            "4. 解释温度趋势（如「卧室温度在上升吗？」）\n" +
            "5. 推荐场景模式（如「晚上睡觉用什么模式？」）\n" +
            "\n" +
            "回复要求：中文回复，友好专业，温度保留一位小数。";

    @Inject
    public ChatAssistantEngine(SensorConfigDao sensorDao,
                                TemperatureLogDao tempDao,
                                AlertLogDao alertDao) {
        this.sensorDao = sensorDao;
        this.tempDao = tempDao;
        this.alertDao = alertDao;
        this.baseHttpClient = new OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    public String sendMessage(String userMessage, String apiKey) throws IOException {
        long startTime = System.currentTimeMillis();

        List<ChatRequest.Message> messages = new ArrayList<>();
        messages.add(new ChatRequest.Message("system", buildFullSystemPrompt()));
        messages.add(new ChatRequest.Message("user", userMessage));

        ChatRequest request = new ChatRequest(messages);
        request.temperature = 0.7;
        request.maxTokens = 500;

        ChatApiService service = createService(apiKey);
        retrofit2.Call<ChatResponse> call = service.sendMessage(request);
        retrofit2.Response<ChatResponse> response = call.execute();

        long elapsed = System.currentTimeMillis() - startTime;
        Log.d(TAG, "API call: " + elapsed + "ms, tokens: "
                + (response.body() != null && response.body().usage != null
                    ? response.body().usage.totalTokens : "N/A"));

        if (response.isSuccessful() && response.body() != null) {
            String content = response.body().getContent();
            if (content != null && !content.trim().isEmpty()) {
                return content.trim();
            }
        }

        if (!response.isSuccessful()) {
            String errorBody = response.errorBody() != null
                    ? response.errorBody().string() : "Unknown error";
            Log.e(TAG, "API error " + response.code() + ": " + errorBody);

            switch (response.code()) {
                case 401: return "API Key 无效，请检查设置。获取 Key: platform.deepseek.com";
                case 429: return "请求过于频繁，请稍后再试。";
                case 402: return "API 余额不足，请充值。";
            }
            if (response.code() >= 500) {
                return "DeepSeek 服务暂时不可用，请稍后重试。";
            }
            return "请求失败 (错误码: " + response.code() + ")，请检查网络连接。";
        }

        return "抱歉，未能获取到回复，请重试。";
    }

    private ChatApiService createService(String apiKey) {
        ChatApiService cached = serviceCache.get(apiKey);
        if (cached != null) return cached;

        OkHttpClient client = baseHttpClient.newBuilder()
                .addInterceptor(chain -> {
                    okhttp3.Request request = chain.request().newBuilder()
                            .header("Authorization", "Bearer " + apiKey)
                            .header("Content-Type", "application/json")
                            .build();
                    return chain.proceed(request);
                })
                .build();

        ChatApiService service = new Retrofit.Builder()
                .baseUrl("https://api.deepseek.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build()
                .create(ChatApiService.class);

        serviceCache.put(apiKey, service);
        return service;
    }

    private String buildFullSystemPrompt() {
        StringBuilder sb = new StringBuilder(SYSTEM_PROMPT);
        sb.append("\n\n=== 实时传感器数据 ===\n");

        try {
            List<SensorConfigEntity> sensors = sensorDao.getActiveSensorsSync();
            if (sensors == null || sensors.isEmpty()) {
                sb.append("传感器数据暂无\n");
            } else {
                for (SensorConfigEntity sensor : sensors) {
                    TemperatureLogEntity latest = tempDao.getLatestSync(sensor.id);
                    String status = sensor.isActive ? "在线" : "离线";
                    String tempStr = latest != null
                            ? String.format(Locale.getDefault(), "%.1f°C", latest.temperature)
                            : "无数据";

                    List<TemperatureLogEntity> recentPoints =
                            tempDao.getLatestSyncList(sensor.id, 5);
                    String trend = buildTrendString(recentPoints);

                    sb.append(String.format("[%s] 当前 %s | %s | 阈值 %.1f°C | 趋势: %s\n",
                            sensor.sensorName, tempStr, status, sensor.highThreshold, trend));
                }
            }

            List<AlertLogEntity> unhandled = alertDao.getUnhandledAlertsSync();
            if (unhandled != null && !unhandled.isEmpty()) {
                sb.append("\n=== 活跃告警 ===\n");
                for (AlertLogEntity alert : unhandled) {
                    String sensorName = findSensorName(sensors, alert.sensorId);
                    double dev = alert.currentTemp - alert.thresholdTemp;
                    String devStr = dev > 0
                            ? String.format(Locale.getDefault(), "超阈值 +%.1f°C", dev)
                            : String.format(Locale.getDefault(), "低于阈值 %.1f°C", Math.abs(dev));
                    String levelStr = alert.alertLevel.equals("emergency") ? "紧急告警" :
                            alert.alertLevel.equals("critical") ? "严重告警" : "预警";
                    sb.append(String.format("%s: %s (%.1f°C, %s)\n",
                            sensorName, levelStr, alert.currentTemp, devStr));
                }
            } else {
                sb.append("\n=== 活跃告警 ===\n无活跃告警\n");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error building prompt", e);
            sb.append("（传感器数据读取异常）\n");
        }

        return sb.toString();
    }

    private String buildTrendString(List<TemperatureLogEntity> points) {
        if (points == null || points.isEmpty()) return "无数据";
        // points are in DESC order (newest first), reverse for chronological
        List<TemperatureLogEntity> ordered = new ArrayList<>(points);
        Collections.reverse(ordered);
        StringBuilder trend = new StringBuilder();
        for (int i = 0; i < ordered.size(); i++) {
            trend.append(String.format(Locale.getDefault(), "%.1f", ordered.get(i).temperature));
            if (i < ordered.size() - 1) trend.append("→");
        }
        return trend.toString();
    }

    private String findSensorName(List<SensorConfigEntity> sensors, long sensorId) {
        if (sensors != null) {
            for (SensorConfigEntity s : sensors) {
                if (s.id == sensorId) return s.sensorName;
            }
        }
        return "传感器#" + sensorId;
    }
}
