package com.thermoguard.app.di;

import android.content.Context;
import android.content.SharedPreferences;

import com.thermoguard.app.ai.ChatAssistantEngine;
import com.thermoguard.app.data.local.SharedPrefsManager;
import com.thermoguard.app.data.local.dao.AlertLogDao;
import com.thermoguard.app.data.local.dao.SensorConfigDao;
import com.thermoguard.app.data.local.dao.TemperatureLogDao;
import com.thermoguard.app.data.mock.MockDataGenerator;
import com.thermoguard.app.data.mock.MockDataSource;
import com.thermoguard.app.data.remote.ApiService;
import com.thermoguard.app.data.remote.MqttClientManager;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Module
@InstallIn(SingletonComponent.class)
public class AppModule {

    @Provides
    @Singleton
    public SharedPreferences provideSharedPreferences(@ApplicationContext Context context) {
        return context.getSharedPreferences("thermoguard_prefs", Context.MODE_PRIVATE);
    }

    @Provides
    @Singleton
    public MockDataGenerator provideMockDataGenerator(
            TemperatureLogDao tempDao,
            SensorConfigDao sensorDao,
            SharedPrefsManager prefsManager) {
        return new MockDataGenerator(tempDao, sensorDao, prefsManager);
    }

    @Provides
    @Singleton
    public MockDataSource provideMockDataSource(MockDataGenerator generator) {
        return new MockDataSource(generator);
    }

    @Provides
    @Singleton
    public MqttClientManager provideMqttClientManager() {
        return new MqttClientManager();
    }

    @Provides
    @Singleton
    public ChatAssistantEngine provideChatAssistantEngine(
            SensorConfigDao sensorDao,
            TemperatureLogDao tempDao,
            AlertLogDao alertDao) {
        return new ChatAssistantEngine(sensorDao, tempDao, alertDao);
    }

    @Provides
    @Singleton
    public ApiService provideApiService() {
        return new Retrofit.Builder()
            .baseUrl("http://10.0.2.2:3000/")  // Android 模拟器访问本机
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService.class);
    }
}
