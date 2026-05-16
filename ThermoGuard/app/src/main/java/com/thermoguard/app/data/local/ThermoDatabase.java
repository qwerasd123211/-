package com.thermoguard.app.data.local;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.thermoguard.app.data.local.converter.Converters;
import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.EnergyLogDao;
import com.thermoguard.app.data.local.dao.ScenarioConfigDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.dao.UserHabitLogDao;
import com.thermoguard.app.data.local.entity.AlertLogEntity;
import com.thermoguard.app.data.local.entity.EnergyLogEntity;
import com.thermoguard.app.data.local.entity.ScenarioConfigEntity;
import com.thermoguard.app.data.local.entity.SensorConfigEntity;
import com.thermoguard.app.data.local.entity.TemperatureLogEntity;
import com.thermoguard.app.data.local.entity.UserHabitLogEntity;

@Database(
    entities = {
        SensorConfigEntity.class,
        TemperatureLogEntity.class,
        AlertLogEntity.class,
        ScenarioConfigEntity.class,
        EnergyLogEntity.class,
        UserHabitLogEntity.class
    },
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters.class)
public abstract class ThermoDatabase extends RoomDatabase {
    public abstract SensorConfigDao sensorConfigDao();
    public abstract TemperatureLogDao temperatureLogDao();
    public abstract AlertLogDao alertLogDao();
    public abstract ScenarioConfigDao scenarioConfigDao();
    public abstract EnergyLogDao energyLogDao();
    public abstract UserHabitLogDao userHabitLogDao();
}
