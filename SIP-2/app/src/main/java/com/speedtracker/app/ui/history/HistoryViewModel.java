package com.speedtracker.app.ui.history;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.speedtracker.app.database.SpeedTestRepository;
import com.speedtracker.app.database.SpeedTestResult;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryViewModel extends AndroidViewModel {
    private final SpeedTestRepository repository;
    private final LiveData<List<SpeedTestResult>> allSpeedTests;
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final ExecutorService executorService;

    public HistoryViewModel(Application application) {
        super(application);
        repository = new SpeedTestRepository(application);
        allSpeedTests = repository.getAllSpeedTests();
        executorService = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<SpeedTestResult>> getAllSpeedTests() {
        return allSpeedTests;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void delete(SpeedTestResult result) {
        repository.delete(result);
    }

    public void deleteAll() {
        repository.deleteAll();
    }

    public void deleteSpeedTest(SpeedTestResult speedTest) {
        if (speedTest != null) {
            isLoading.postValue(true);
            executorService.execute(() -> {
                try {
                    repository.delete(speedTest);
                    error.postValue(null);
                } catch (Exception e) {
                    error.postValue("Failed to delete speed test: " + e.getMessage());
                } finally {
                    isLoading.postValue(false);
                }
            });
        }
    }

    public void deleteAllSpeedTests() {
        isLoading.postValue(true);
        executorService.execute(() -> {
            try {
                repository.deleteAll();
                error.postValue(null);
            } catch (Exception e) {
                error.postValue("Failed to clear history: " + e.getMessage());
            } finally {
                isLoading.postValue(false);
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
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