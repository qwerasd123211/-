package com.thermoguard.app.data.mock;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.thermoguard.app.data.local.entity.TemperatureLogEntity;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class MockDataSource {
    private final MockDataGenerator generator;
    private final MutableLiveData<List<TemperatureLogEntity>> liveReadings = new MutableLiveData<>();

    @Inject
    public MockDataSource(MockDataGenerator generator) {
        this.generator = generator;
        this.liveReadings.setValue(new ArrayList<>());
        generator.setMockDataSource(this);
    }

    public void start() {
        generator.start();
    }

    public void stop() {
        generator.stop();
    }

    public LiveData<List<TemperatureLogEntity>> getLiveReadings() {
        return liveReadings;
    }

    public void postReadings(List<TemperatureLogEntity> readings) {
        liveReadings.postValue(readings);
    }

    public MockDataGenerator getGenerator() {
        return generator;
    }
}
