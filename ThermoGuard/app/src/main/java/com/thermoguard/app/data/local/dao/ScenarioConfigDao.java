package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.ScenarioConfigEntity;

import java.util.List;

@Dao
public interface ScenarioConfigDao {
    @Query("SELECT * FROM scenario_config ORDER BY id")
    LiveData<List<ScenarioConfigEntity>> getAllScenarios();

    @Query("SELECT * FROM scenario_config WHERE scenario_name = :name")
    LiveData<ScenarioConfigEntity> getScenario(String name);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdate(ScenarioConfigEntity scenario);
}
