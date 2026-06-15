package com.thermoguard.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "user_habit_log")
public class UserHabitLogEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @NonNull
    @ColumnInfo(name = "action_type")
    public String actionType = "";

    @Nullable
    @ColumnInfo(name = "target_temp")
    public Double targetTemp;

    @ColumnInfo(name = "hour_of_day")
    public int hourOfDay;

    @ColumnInfo(name = "day_of_week")
    public int dayOfWeek;

    @Nullable
    @ColumnInfo(name = "outdoor_temp")
    public Double outdoorTemp;

    @ColumnInfo(name = "timestamp")
    public long timestamp;
}
