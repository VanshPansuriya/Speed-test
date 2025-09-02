package com.speedtracker.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import com.speedtracker.app.database.SpeedTestResult;
import java.util.List;

@Dao
public interface SpeedTestDao {
    @Insert
    void insert(SpeedTestResult result);

    @Query("SELECT * FROM speed_test_results ORDER BY timestamp DESC")
    LiveData<List<SpeedTestResult>> getAllSpeedTests();

    @Query("SELECT * FROM speed_test_results WHERE id = :id")
    LiveData<SpeedTestResult> getSpeedTestById(long id);

    @Delete
    void delete(SpeedTestResult result);

    @Query("DELETE FROM speed_test_results")
    void deleteAll();
} 