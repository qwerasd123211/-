package com.thermoguard.app.di;

import android.content.Context;

import androidx.room.Room;

import com.thermoguard.app.data.local.ThermoDatabase;
import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.EnergyLogDao;
import com.thermoguard.app.data.local.dao.ScenarioConfigDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.local.dao.UserHabitLogDao;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public ThermoDatabase provideDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(
                context.getApplicationContext(),
                ThermoDatabase.class,
                "thermoguard.db")
            .fallbackToDestructiveMigration()
            .allowMainThreadQueries()
            .build();
    }

    @Provides
    @Singleton
    public SensorConfigDao provideSensorConfigDao(ThermoDatabase db) {
        return db.sensorConfigDao();
    }

    @Provides
    @Singleton
    public TemperatureLogDao provideTemperatureLogDao(ThermoDatabase db) {
        return db.temperatureLogDao();
    }

    @Provides
    @Singleton
    public AlertLogDao provideAlertLogDao(ThermoDatabase db) {
        return db.alertLogDao();
    }

    @Provides
    @Singleton
    public ScenarioConfigDao provideScenarioConfigDao(ThermoDatabase db) {
        return db.scenarioConfigDao();
    }

    @Provides
    @Singleton
    public EnergyLogDao provideEnergyLogDao(ThermoDatabase db) {
        return db.energyLogDao();
    }

    @Provides
    @Singleton
    public UserHabitLogDao provideUserHabitLogDao(ThermoDatabase db) {
        return db.userHabitLogDao();
    }
}
