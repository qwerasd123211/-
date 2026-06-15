package com.thermoguard.app.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class AlertMuteReceiver extends BroadcastReceiver {
    private static final String TAG = "AlertMuteReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "Mute action received");
        AlertNotificationService.stopSound();
    }
}
