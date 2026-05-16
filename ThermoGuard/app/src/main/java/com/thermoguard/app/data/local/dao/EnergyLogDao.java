package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.EnergyLogEntity;

import java.util.List;

@Dao
public interface EnergyLogDao {
    @Query("SELECT * FROM energy_log WHERE recorded_date BETWEEN :from AND :to ORDER BY recorded_date DESC")
    LiveData<List<EnergyLogEntity>> getEnergyInRange(String from, String to);

    @Insert
    void insert(EnergyLogEntity log);

    @Query("SELECT SUM(consumption_kwh) FROM energy_log WHERE recorded_date BETWEEN :from AND :to")
    LiveData<Double> getTotalKwh(String from, String to);

    @Query("SELECT SUM(carbon_kg) FROM energy_log WHERE recorded_date BETWEEN :from AND :to")
    LiveData<Double> getTotalCarbon(String from, String to);
}
