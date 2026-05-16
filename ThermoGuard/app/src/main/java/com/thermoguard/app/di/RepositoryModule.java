package com.thermoguard.app.di;

import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.ScenarioConfigDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.mock.MockDataSource;
import com.thermoguard.app.repository.AlertRepository;
import com.thermoguard.app.repository.ScenarioRepository;
import com.thermoguard.app.repository.SensorRepository;
import com.thermoguard.app.repository.TemperatureRepository;
import com.thermoguard.app.repository.UserPreferencesRepository;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

@Module
@InstallIn(SingletonComponent.class)
public class RepositoryModule {

    @Provides
    @Singleton
    public SensorRepository provideSensorRepository(SensorConfigDao dao) {
        return new SensorRepository(dao);
    }

    @Provides
    @Singleton
    public TemperatureRepository provideTemperatureRepository(
            TemperatureLogDao dao,
            MockDataSource mockSource) {
        return new TemperatureRepository(dao, mockSource);
    }

    @Provides
    @Singleton
    public AlertRepository provideAlertRepository(AlertLogDao dao) {
        return new AlertRepository(dao);
    }

    @Provides
    @Singleton
    public ScenarioRepository provideScenarioRepository(ScenarioConfigDao dao) {
        return new ScenarioRepository(dao);
    }

    @Provides
    @Singleton
    public UserPreferencesRepository provideUserPreferencesRepository(SharedPrefsManager spm) {
        return new UserPreferencesRepository(spm);
    }
}
