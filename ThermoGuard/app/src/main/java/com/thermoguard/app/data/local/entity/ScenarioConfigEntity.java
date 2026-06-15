package com.thermoguard.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "scenario_config")
public class ScenarioConfigEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @NonNull
    @ColumnInfo(name = "scenario_name")
    public String scenarioName = "";

    @NonNull
    @ColumnInfo(name = "scene_json")
    public String sceneJson = "{}";

    @ColumnInfo(name = "is_enabled")
    public boolean isEnabled = true;

    @Nullable
    @ColumnInfo(name = "trigger_time")
    public String triggerTime;

    @Nullable
    @ColumnInfo(name = "trigger_gps")
    public String triggerGps;
}
