package com.speedtracker.app.database;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.speedtracker.app.database.SpeedTestResult;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SpeedTestRepository {
    private final SpeedTestDao speedTestDao;
    private final LiveData<List<SpeedTestResult>> allSpeedTests;
    private final ExecutorService executorService;

    public SpeedTestRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        speedTestDao = db.speedTestDao();
        allSpeedTests = speedTestDao.getAllSpeedTests();
        executorService = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<SpeedTestResult>> getAllSpeedTests() {
        return speedTestDao.getAllSpeedTests();
    }

    public LiveData<SpeedTestResult> getSpeedTestById(long id) {
        return speedTestDao.getSpeedTestById(id);
    }

    public void insert(SpeedTestResult speedTest) {
        executorService.execute(() -> speedTestDao.insert(speedTest));
    }

    public void delete(SpeedTestResult result) {
        executorService.execute(() -> speedTestDao.delete(result));
    }

    public void deleteAll() {
        executorService.execute(() -> speedTestDao.deleteAll());
    }

    public void cleanup() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(1, java.util.concurrent.TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
} 