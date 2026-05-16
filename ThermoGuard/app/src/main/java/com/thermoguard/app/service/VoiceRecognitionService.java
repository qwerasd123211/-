package com.thermoguard.app.service;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class VoiceRecognitionService extends Service {
    private static final String TAG = "VoiceRecognitionService";

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "Voice recognition not available in demo mode");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
