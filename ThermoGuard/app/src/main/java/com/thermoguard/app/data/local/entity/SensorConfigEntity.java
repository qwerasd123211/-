package com.thermoguard.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sensor_config")
public class SensorConfigEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @NonNull
    @ColumnInfo(name = "sensor_name")
    public String sensorName = "";

    @NonNull
    @ColumnInfo(name = "sensor_type")
    public String sensorType = "temperature";

    @Nullable
    @ColumnInfo(name = "device_mac")
    public String deviceMac;

    @Nullable
    @ColumnInfo(name = "location")
    public String location;

    @ColumnInfo(name = "is_active")
    public boolean isActive = true;

    @ColumnInfo(name = "high_threshold")
    public double highThreshold = 35.0;

    @ColumnInfo(name = "low_threshold")
    public double lowThreshold = 5.0;

    @ColumnInfo(name = "calibration")
    public double calibration = 0.0;

    @ColumnInfo(name = "created_at")
    public long createdAt;
}
