package com.thermoguard.app.data.local.entity;

import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "temperature_log",
    foreignKeys = @ForeignKey(
        entity = SensorConfigEntity.class,
        parentColumns = "id",
        childColumns = "sensor_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("sensor_id"), @Index("recorded_at")}
)
public class TemperatureLogEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @ColumnInfo(name = "sensor_id")
    public long sensorId;

    @ColumnInfo(name = "temperature")
    public double temperature;

    @Nullable
    @ColumnInfo(name = "humidity")
    public Double humidity;

    @Nullable
    @ColumnInfo(name = "battery_level")
    public Double batteryLevel;

    @Nullable
    @ColumnInfo(name = "signal_strength")
    public Integer signalStrength;

    @ColumnInfo(name = "recorded_at")
    public long recordedAt;
}
