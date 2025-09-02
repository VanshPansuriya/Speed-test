package com.speedtracker.app.ui.usage;

import android.app.Application;
import android.net.TrafficStats;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import java.util.concurrent.TimeUnit;

public class UsageViewModel extends AndroidViewModel {
    private final MutableLiveData<String> mText;
    private final MutableLiveData<Long> totalRxBytes;
    private final MutableLiveData<Long> totalTxBytes;
    private final MutableLiveData<Long> mobileRxBytes;
    private final MutableLiveData<Long> mobileTxBytes;
    private final MutableLiveData<Long> wifiRxBytes;
    private final MutableLiveData<Long> wifiTxBytes;
    private long lastUpdateTime;
    private long lastTotalRx;
    private long lastTotalTx;
    private long lastMobileRx;
    private long lastMobileTx;
    private long lastWifiRx;
    private long lastWifiTx;

    public UsageViewModel(Application application) {
        super(application);
        mText = new MutableLiveData<>();
        totalRxBytes = new MutableLiveData<>();
        totalTxBytes = new MutableLiveData<>();
        mobileRxBytes = new MutableLiveData<>();
        mobileTxBytes = new MutableLiveData<>();
        wifiRxBytes = new MutableLiveData<>();
        wifiTxBytes = new MutableLiveData<>();
        
        lastUpdateTime = System.currentTimeMillis();
        updateUsageStats();
    }

    public void updateUsageStats() {
        long currentTime = System.currentTimeMillis();
        long timeDiff = currentTime - lastUpdateTime;
        
        // Get current stats
        long currentTotalRx = TrafficStats.getTotalRxBytes();
        long currentTotalTx = TrafficStats.getTotalTxBytes();
        long currentMobileRx = TrafficStats.getMobileRxBytes();
        long currentMobileTx = TrafficStats.getMobileTxBytes();
        
        // Calculate WiFi stats
        long currentWifiRx = currentTotalRx - currentMobileRx;
        long currentWifiTx = currentTotalTx - currentMobileTx;
        
        // Calculate rates (bytes per second)
        if (timeDiff > 0) {
            long totalRxRate = (currentTotalRx - lastTotalRx) * 1000 / timeDiff;
            long totalTxRate = (currentTotalTx - lastTotalTx) * 1000 / timeDiff;
            long mobileRxRate = (currentMobileRx - lastMobileRx) * 1000 / timeDiff;
            long mobileTxRate = (currentMobileTx - lastMobileTx) * 1000 / timeDiff;
            long wifiRxRate = (currentWifiRx - lastWifiRx) * 1000 / timeDiff;
            long wifiTxRate = (currentWifiTx - lastWifiTx) * 1000 / timeDiff;
            
            // Update LiveData
            totalRxBytes.postValue(totalRxRate);
            totalTxBytes.postValue(totalTxRate);
            mobileRxBytes.postValue(mobileRxRate);
            mobileTxBytes.postValue(mobileTxRate);
            wifiRxBytes.postValue(wifiRxRate);
            wifiTxBytes.postValue(wifiTxRate);
            
            // Update text
            String stats = String.format(
                "Total: %.2f MB/s ↓ %.2f MB/s ↑\n" +
                "Mobile: %.2f MB/s ↓ %.2f MB/s ↑\n" +
                "WiFi: %.2f MB/s ↓ %.2f MB/s ↑",
                totalRxRate / (1024.0 * 1024.0),
                totalTxRate / (1024.0 * 1024.0),
                mobileRxRate / (1024.0 * 1024.0),
                mobileTxRate / (1024.0 * 1024.0),
                wifiRxRate / (1024.0 * 1024.0),
                wifiTxRate / (1024.0 * 1024.0)
            );
            mText.postValue(stats);
        }
        
        // Update last values
        lastUpdateTime = currentTime;
        lastTotalRx = currentTotalRx;
        lastTotalTx = currentTotalTx;
        lastMobileRx = currentMobileRx;
        lastMobileTx = currentMobileTx;
        lastWifiRx = currentWifiRx;
        lastWifiTx = currentWifiTx;
    }

    public LiveData<String> getText() {
        return mText;
    }

    public LiveData<Long> getTotalRxBytes() {
        return totalRxBytes;
    }

    public LiveData<Long> getTotalTxBytes() {
        return totalTxBytes;
    }

    public LiveData<Long> getMobileRxBytes() {
        return mobileRxBytes;
    }

    public LiveData<Long> getMobileTxBytes() {
        return mobileTxBytes;
    }

    public LiveData<Long> getWifiRxBytes() {
        return wifiRxBytes;
    }

    public LiveData<Long> getWifiTxBytes() {
        return wifiTxBytes;
    }
} 