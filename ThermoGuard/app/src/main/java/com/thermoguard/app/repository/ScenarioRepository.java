package com.thermoguard.app.repository;

import androidx.lifecycle.LiveData;

import com.thermoguard.app.data.local.dao.ScenarioConfigDao;
import com.thermoguard.app.data.local.entity.ScenarioConfigEntity;

import java.util.List;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class ScenarioRepository {
    private final ScenarioConfigDao dao;

    @Inject
    public ScenarioRepository(ScenarioConfigDao dao) {
        this.dao = dao;
    }

    public LiveData<List<ScenarioConfigEntity>> getAllScenarios() {
        return dao.getAllScenarios();
    }

    public LiveData<ScenarioConfigEntity> getScenario(String name) {
        return dao.getScenario(name);
    }

    public void insertOrUpdate(ScenarioConfigEntity scenario) {
        dao.insertOrUpdate(scenario);
    }
}
