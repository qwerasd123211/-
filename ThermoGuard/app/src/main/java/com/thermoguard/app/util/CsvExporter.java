package com.thermoguard.app.util;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import com.thermoguard.app.data.local.entity.TemperatureLogEntity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvExporter {
    private static final String TAG = "CsvExporter";

    private CsvExporter() {}

    public static Uri export(Context context, List<TemperatureLogEntity> data,
                             String sensorName) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("Timestamp,Sensor Name,Temperature (C),Humidity (%),Battery (%),Signal (RSSI)\n");

        for (TemperatureLogEntity log : data) {
            sb.append(DateUtils.formatTimestamp(log.recordedAt)).append(",");
            sb.append(sensorName).append(",");
            sb.append(String.format("%.2f", log.temperature)).append(",");
            sb.append(log.humidity != null ? String.format("%.1f", log.humidity) : "").append(",");
            sb.append(log.batteryLevel != null ? String.format("%.1f", log.batteryLevel) : "").append(",");
            sb.append(log.signalStrength != null ? log.signalStrength : "").append("\n");
        }

        String fileName = "ThermoGuard_" + sensorName.replace(" ", "_") + "_"
                + DateUtils.formatDate(System.currentTimeMillis()) + ".csv";

        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!dir.exists()) dir.mkdirs();

        File file = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(file);
             OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
            writer.write(sb.toString());
            writer.flush();
        }

        Log.d(TAG, "CSV exported to: " + file.getAbsolutePath());
        return Uri.fromFile(file);
    }
}
