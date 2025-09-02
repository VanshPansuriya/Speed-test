package com.speedtracker.app.viewmodel;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.speedtracker.app.database.SpeedTestRepository;
import com.speedtracker.app.database.SpeedTestResult;
import java.util.List;

public class HistoryViewModel extends AndroidViewModel {
    private final SpeedTestRepository repository;
    private final LiveData<List<SpeedTestResult>> allSpeedTests;

    public HistoryViewModel(Application application) {
        super(application);
        repository = new SpeedTestRepository(application);
        allSpeedTests = repository.getAllSpeedTests();
    }

    public LiveData<List<SpeedTestResult>> getAllSpeedTests() {
        return allSpeedTests;
    }

    public void insert(SpeedTestResult speedTest) {
        repository.insert(speedTest);
    }

    public void deleteAll() {
        repository.deleteAll();
    }
} 