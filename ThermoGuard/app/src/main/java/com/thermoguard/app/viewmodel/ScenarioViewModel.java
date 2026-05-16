package com.thermoguard.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.thermoguard.app.data.local.entity.ScenarioConfigEntity;
import com.thermoguard.app.repository.ScenarioRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ScenarioViewModel extends ViewModel {

    private final ScenarioRepository scenarioRepo;
    private final MutableLiveData<String> activeScenario = new MutableLiveData<>("");

    @Inject
    public ScenarioViewModel(ScenarioRepository scenarioRepo) {
        this.scenarioRepo = scenarioRepo;
    }

    public LiveData<List<ScenarioConfigEntity>> getAllScenarios() {
        return scenarioRepo.getAllScenarios();
    }

    public LiveData<String> getActiveScenario() {
        return activeScenario;
    }

    public void activateScenario(String name) {
        activeScenario.setValue(name);
    }

    public void saveScenario(ScenarioConfigEntity scenario) {
        scenarioRepo.insertOrUpdate(scenario);
    }
}
