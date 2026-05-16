package com.thermoguard.app.data.remote;

import android.util.Log;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class MqttClientManager {
    private static final String TAG = "MqttClientManager";

    @Inject
    public MqttClientManager() {
    }

    public void connect(String brokerUrl, String username, String password) {
        Log.d(TAG, "MQTT not connected (mock mode). Would connect to: " + brokerUrl);
    }

    public void disconnect() {
        Log.d(TAG, "MQTT disconnect (mock mode)");
    }

    public void publish(String topic, String payload) {
        Log.d(TAG, "MQTT publish (mock) — topic: " + topic + " payload: " + payload);
    }

    public void subscribe(String topic) {
        Log.d(TAG, "MQTT subscribe (mock) — topic: " + topic);
    }
}
