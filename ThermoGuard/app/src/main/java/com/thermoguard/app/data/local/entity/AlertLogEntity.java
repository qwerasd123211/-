package com.thermoguard.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
    tableName = "alert_log",
    foreignKeys = @ForeignKey(
        entity = SensorConfigEntity.class,
        parentColumns = "id",
        childColumns = "sensor_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("sensor_id"), @Index("created_at")}
)
public class AlertLogEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @ColumnInfo(name = "sensor_id")
    public long sensorId;

    @NonNull
    @ColumnInfo(name = "alert_level")
    public String alertLevel = "warning";

    @NonNull
    @ColumnInfo(name = "alert_type")
    public String alertType = "high_temp";

    @ColumnInfo(name = "current_temp")
    public double currentTemp;

    @ColumnInfo(name = "threshold_temp")
    public double thresholdTemp;

    @ColumnInfo(name = "is_handled")
    public boolean isHandled = false;

    @Nullable
    @ColumnInfo(name = "handled_at")
    public Long handledAt;

    @Nullable
    @ColumnInfo(name = "handled_by")
    public String handledBy;

    @ColumnInfo(name = "created_at")
    public long createdAt;
}
