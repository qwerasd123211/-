package com.thermoguard.app.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "energy_log")
public class EnergyLogEntity {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    public long id;

    @NonNull
    @ColumnInfo(name = "device_name")
    public String deviceName = "";

    @ColumnInfo(name = "power_watts")
    public double powerWatts;

    @ColumnInfo(name = "duration_min")
    public double durationMin;

    @ColumnInfo(name = "consumption_kwh")
    public double consumptionKwh;

    @ColumnInfo(name = "carbon_kg")
    public double carbonKg;

    @NonNull
    @ColumnInfo(name = "recorded_date")
    public String recordedDate = "";
}
