package com.thermoguard.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.thermoguard.app.data.local.entity.UserHabitLogEntity;

import java.util.List;

@Dao
public interface UserHabitLogDao {
    @Query("SELECT * FROM user_habit_log ORDER BY timestamp DESC LIMIT :limit")
    LiveData<List<UserHabitLogEntity>> getRecentHabits(int limit);

    @Insert
    void insert(UserHabitLogEntity habit);
}
