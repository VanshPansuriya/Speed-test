package com.speedtracker.app.ui.dashboard;

import android.app.Application;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.telephony.TelephonyManager;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.speedtracker.app.database.SpeedTestRepository;
import com.speedtracker.app.database.SpeedTestResult;
import com.speedtracker.app.model.NetworkStatus;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.util.Log;

public class DashboardViewModel extends AndroidViewModel {
    private final SpeedTestRepository repository;
    private final ExecutorService executorService;
    private final MutableLiveData<String> networkType = new MutableLiveData<>();
    private final MutableLiveData<String> networkName = new MutableLiveData<>();
    private final MutableLiveData<String> ipAddress = new MutableLiveData<>();
    private final MutableLiveData<String> signalStrength = new MutableLiveData<>();
    private final MutableLiveData<Double> downloadSpeed = new MutableLiveData<>();
    private final MutableLiveData<Double> uploadSpeed = new MutableLiveData<>();
    private final MutableLiveData<Double> ping = new MutableLiveData<>();
    private final MutableLiveData<NetworkStatus> networkInfo = new MutableLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        repository = new SpeedTestRepository(application);
        executorService = Executors.newSingleThreadExecutor();
    }

    public void updateNetworkInfo(NetworkStatus info) {
        networkInfo.postValue(info);
        networkType.postValue(info.getNetworkType());
        networkName.postValue(info.getNetworkName());
        ipAddress.postValue(info.getIpAddress());
        signalStrength.postValue(info.getSignalStrength());
    }

    public void updateNetworkInfo() {
        Context context = getApplication();
        ConnectivityManager connectivityManager = 
            (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        
        if (connectivityManager != null) {
            Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork != null) {
                NetworkCapabilities capabilities = 
                    connectivityManager.getNetworkCapabilities(activeNetwork);
                
                if (capabilities != null) {
                    String type;
                    String name = "Unknown";
                    String strength = "Unknown";
                    String ip = getIPAddress();

                    // Update network type
                    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        type = "Wi-Fi";
                        WifiManager wifiManager = 
                            (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
                        if (wifiManager != null) {
                            WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                            if (wifiInfo != null) {
                                String ssid = wifiInfo.getSSID();
                                if (ssid != null && ssid.startsWith("\"") && ssid.endsWith("\"")) {
                                    ssid = ssid.substring(1, ssid.length() - 1);
                                }
                                name = ssid;
                                int level = WifiManager.calculateSignalLevel(wifiInfo.getRssi(), 5);
                                strength = level + "/5";
                            }
                        }
                    } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        type = getMobileNetworkType();
                        TelephonyManager telephonyManager = 
                            (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
                        if (telephonyManager != null) {
                            name = telephonyManager.getNetworkOperatorName();
                            int level = telephonyManager.getSignalStrength().getLevel();
                            strength = level + "/4";
                        }
                    } else {
                        type = "Unknown";
                    }

                    // Update all LiveData objects
                    networkType.postValue(type);
                    networkName.postValue(name);
                    ipAddress.postValue(ip);
                    signalStrength.postValue(strength);

                    // Update combined NetworkInfo
                    NetworkStatus networkStatus = new NetworkStatus(context);
                    networkInfo.postValue(networkStatus);
                }
            }
        }
    }

    private String getIPAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface intf : interfaces) {
                List<InetAddress> addrs = Collections.list(intf.getInetAddresses());
                for (InetAddress addr : addrs) {
                    if (!addr.isLoopbackAddress()) {
                        String sAddr = addr.getHostAddress();
                        boolean isIPv4 = sAddr.indexOf(':') < 0;
                        if (isIPv4) {
                            return sAddr;
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e("DashboardViewModel", "Error getting IP address", e);
        }
        return "Unknown";
    }

    private String getMobileNetworkType() {
        Context context = getApplication();
        TelephonyManager telephonyManager = 
            (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {
            int networkType = telephonyManager.getNetworkType();
            switch (networkType) {
                case TelephonyManager.NETWORK_TYPE_GPRS:
                case TelephonyManager.NETWORK_TYPE_EDGE:
                case TelephonyManager.NETWORK_TYPE_CDMA:
                case TelephonyManager.NETWORK_TYPE_1xRTT:
                case TelephonyManager.NETWORK_TYPE_IDEN:
                    return "2G";
                case TelephonyManager.NETWORK_TYPE_UMTS:
                case TelephonyManager.NETWORK_TYPE_EVDO_0:
                case TelephonyManager.NETWORK_TYPE_EVDO_A:
                case TelephonyManager.NETWORK_TYPE_HSDPA:
                case TelephonyManager.NETWORK_TYPE_HSUPA:
                case TelephonyManager.NETWORK_TYPE_HSPA:
                case TelephonyManager.NETWORK_TYPE_EVDO_B:
                case TelephonyManager.NETWORK_TYPE_EHRPD:
                case TelephonyManager.NETWORK_TYPE_HSPAP:
                    return "3G";
                case TelephonyManager.NETWORK_TYPE_LTE:
                case TelephonyManager.NETWORK_TYPE_IWLAN:
                    return "4G";
                case TelephonyManager.NETWORK_TYPE_NR:
                    return "5G";
                default:
                    return "Unknown";
            }
        }
        return "Unknown";
    }

    public void updateSpeedTestResults(double download, double upload, double pingMs) {
        downloadSpeed.postValue(download);
        uploadSpeed.postValue(upload);
        ping.postValue(pingMs);
    }

    public LiveData<String> getNetworkType() {
        return networkType;
    }

    public LiveData<String> getNetworkName() {
        return networkName;
    }

    public LiveData<String> getIpAddress() {
        return ipAddress;
    }

    public LiveData<String> getSignalStrength() {
        return signalStrength;
    }

    public LiveData<Double> getDownloadSpeed() {
        return downloadSpeed;
    }

    public LiveData<Double> getUploadSpeed() {
        return uploadSpeed;
    }

    public LiveData<Double> getPing() {
        return ping;
    }

    public void saveSpeedTestResult(double downloadSpeed, double uploadSpeed, int ping) {
        executorService.execute(() -> {
            SpeedTestResult result = new SpeedTestResult(
                System.currentTimeMillis(),
                downloadSpeed,
                uploadSpeed,
                (int) ping,
                0, // jitter
                getNetworkType().getValue(),
                getNetworkName().getValue(),
                getIpAddress().getValue(),
                0 // signal strength
            );
            repository.insert(result);
            Log.d("DashboardViewModel", "Saved speed test result: " + 
                String.format("Download: %.2f Mbps, Upload: %.2f Mbps, Ping: %d ms",
                    downloadSpeed, uploadSpeed, ping));
        });
    }

    public LiveData<NetworkStatus> getNetworkInfo() {
        return networkInfo;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executorService.shutdown();
    }
} 