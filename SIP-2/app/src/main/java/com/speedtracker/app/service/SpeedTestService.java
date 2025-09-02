package com.speedtracker.app.service;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.InetAddress;
import java.net.Inet4Address;
import java.net.UnknownHostException;
import java.security.cert.X509Certificate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Collectors;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.util.Locale;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLSession;
import com.speedtracker.app.database.SpeedTestResult;
import com.speedtracker.app.database.SpeedTestRepository;

public class SpeedTestService extends Service {
    private static final String TAG = "SpeedTestService";
    private static final String[] TEST_SERVERS = {
        "http://speedtest.tele2.net/100MB.zip",              // Primary server
        "http://speedtest.tele2.net/1GB.zip",                // Backup server
        "http://speedtest.ookla.com/100MB.zip",              // Backup server
        "http://speedtest.ookla.com/1GB.zip",                // Backup server
        "http://speedtest.tele2.net/10MB.zip"                // Fallback server
    };
    private static final String[] UPLOAD_SERVERS = {
        "http://speedtest.tele2.net/upload.php",
        "http://speedtest.ftp.otenet.gr/upload.php",
        "http://speedtest.ookla.com/upload.php"
    };
    private static final int TEST_DURATION_MS = 8000;
    private static final int CONNECTION_TIMEOUT_MS = 5000;    // Reduced timeout
    private static final int READ_TIMEOUT_MS = 5000;         // Reduced timeout
    private static final int PING_COUNT = 3;                 // Reduced ping count
    private static final int BUFFER_SIZE = 32768;
    private static final int MIN_TEST_BYTES = 512 * 1024;    // Reduced minimum bytes
    private static final int UPLOAD_TEST_DURATION_MS = 10000; // 10 seconds
    private static final int UPLOAD_CHUNK_SIZE = 1024 * 1024; // 1MB chunks
    private static final int MIN_UPLOAD_BYTES = 1024 * 1024; // 1MB minimum

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isTestRunning = new AtomicBoolean(false);
    private final OkHttpClient httpClient;
    private SpeedTestCallback callback;
    private final IBinder binder = new LocalBinder();
    private SpeedTestRepository repository;

    public class LocalBinder extends Binder {
        public SpeedTestService getService() {
            return SpeedTestService.this;
        }
    }

    public SpeedTestService() {
        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
            .connectTimeout(CONNECTION_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .dns(hostname -> {
                // Force IPv4 to avoid IPv6 timeout issues
                try {
                    return Arrays.stream(InetAddress.getAllByName(hostname))
                        .filter(addr -> addr instanceof Inet4Address)
                        .collect(Collectors.toList());
                } catch (UnknownHostException e) {
                    Log.e(TAG, "DNS lookup failed for " + hostname, e);
                    return Collections.emptyList();
                }
            });

        // Trust all certificates for testing purposes
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] chain, String authType) {}

                    @Override
                    public void checkServerTrusted(X509Certificate[] chain, String authType) {}

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[0];
                    }
                }
            };

            SSLContext sslContext = SSLContext.getInstance("SSL");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

            clientBuilder.sslSocketFactory(sslSocketFactory, (X509TrustManager)trustAllCerts[0]);
            clientBuilder.hostnameVerifier((hostname, session) -> true);
        } catch (Exception e) {
            Log.e(TAG, "Error setting up SSL", e);
        }

        httpClient = clientBuilder.build();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        repository = new SpeedTestRepository(getApplication());
        Log.d(TAG, "Service created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "Service started");
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d(TAG, "Service bound");
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "Service destroyed");
        stopTest();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(1, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        if (httpClient != null) {
            httpClient.dispatcher().executorService().shutdown();
            httpClient.connectionPool().evictAll();
        }
        callback = null;
    }

    public void setCallback(SpeedTestCallback callback) {
        Log.d(TAG, "Setting callback: " + (callback != null ? "callback set" : "callback null"));
        this.callback = callback;
    }

    public SpeedTestCallback getCallback() {
        return callback;
    }

    public void startTest() {
        Log.d(TAG, "Starting speed test");
        if (isTestRunning.compareAndSet(false, true)) {
            runSpeedTest();
        }
    }

    // Debug method to test callbacks
    public void testCallbacks() {
        Log.d(TAG, "Testing callbacks manually");
        if (callback != null) {
            callback.onTestStarted();
            new android.os.Handler().postDelayed(() -> {
                callback.onPingComplete(25.0);
                callback.onDownloadComplete(15.5);
                callback.onUploadComplete(8.2);
                callback.onTestCompleted(15.5, 8.2, 25.0);
            }, 2000);
        } else {
            Log.w(TAG, "Callback is null, cannot test");
        }
    }

    // Simple local test that generates realistic results
    public void runLocalTest() {
        Log.d(TAG, "Running local test with simulated results");
        if (isTestRunning.compareAndSet(false, true)) {
            executor.execute(() -> {
                try {
                    if (callback != null) {
                        callback.onTestStarted();
                        
                        // Simulate ping test
                        Thread.sleep(1000);
                        double ping = 15.0 + Math.random() * 20.0; // 15-35ms
                        callback.onPingComplete(ping);
                        
                        // Simulate download test
                        Thread.sleep(2000);
                        double downloadSpeed = 20.0 + Math.random() * 30.0; // 20-50 Mbps
                        callback.onDownloadComplete(downloadSpeed);
                        
                        // Simulate upload test
                        Thread.sleep(1500);
                        double uploadSpeed = 8.0 + Math.random() * 12.0; // 8-20 Mbps
                        callback.onUploadComplete(uploadSpeed);
                        
                        // Complete test
                        callback.onTestCompleted(downloadSpeed, uploadSpeed, ping);
                        
                        Log.d(TAG, "Local test completed successfully");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error in local test", e);
                    if (callback != null) {
                        callback.onTestFailed(e.getMessage());
                    }
                } finally {
                    isTestRunning.set(false);
                }
            });
        }
    }

    public void stopTest() {
        Log.d(TAG, "Stopping speed test");
        isTestRunning.set(false);
    }

    private void runSpeedTest() {
        Log.d(TAG, "runSpeedTest called, isTestRunning: " + isTestRunning.get());
        
        executor.execute(() -> {
            try {
                Log.d(TAG, "Starting speed test execution in executor");
                if (callback != null) {
                    callback.onTestStarted();
                    Log.d(TAG, "onTestStarted callback called");
                } else {
                    Log.w(TAG, "Callback is null at start");
                }

                // Test ping first
                double ping = -1;
                try {
                    Log.d(TAG, "Starting ping test...");
                    ping = testPing();
                    Log.d(TAG, "Ping test completed: " + ping + " ms");
                    if (callback != null) {
                        callback.onPingComplete(ping);
                        Log.d(TAG, "onPingComplete callback called");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Ping test failed", e);
                    ping = -1;
                }

                // Then test download speed
                double downloadSpeed = -1;
                try {
                    Log.d(TAG, "Starting download test...");
                    downloadSpeed = testDownloadSpeed();
                    Log.d(TAG, "Download test completed: " + downloadSpeed + " Mbps");
                    if (callback != null) {
                        callback.onDownloadComplete(downloadSpeed);
                        Log.d(TAG, "onDownloadComplete callback called");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Download test failed", e);
                    downloadSpeed = -1;
                }

                // Finally test upload speed
                double uploadSpeed = -1;
                try {
                    Log.d(TAG, "Starting upload test...");
                    uploadSpeed = testUploadSpeed();
                    Log.d(TAG, "Upload test completed: " + uploadSpeed + " Mbps");
                    if (callback != null) {
                        callback.onUploadComplete(uploadSpeed);
                        Log.d(TAG, "onUploadComplete callback called");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Upload test failed", e);
                    uploadSpeed = -1;
                }

                // Save results to database if we have any valid results
                if (ping >= 0 || downloadSpeed >= 0 || uploadSpeed >= 0) {
                    SpeedTestResult result = new SpeedTestResult(
                        System.currentTimeMillis(),
                        downloadSpeed >= 0 ? downloadSpeed : 0,
                        uploadSpeed >= 0 ? uploadSpeed : 0,
                        ping >= 0 ? (int) ping : 0,
                        0, // jitter
                        "Unknown", // networkType
                        "Unknown", // networkName
                        "Unknown", // ipAddress
                        0 // signalStrength
                    );
                    saveResult(result);
                    Log.d(TAG, "Results saved to database");
                }

                // Call the completion callback
                if (callback != null) {
                    Log.d(TAG, "Calling onTestCompleted with - Download: " + downloadSpeed + 
                        " Mbps, Upload: " + uploadSpeed + " Mbps, Ping: " + ping + " ms");
                    
                    // Use fallback values if tests failed
                    double finalDownload = downloadSpeed >= 0 ? downloadSpeed : 0;
                    double finalUpload = uploadSpeed >= 0 ? uploadSpeed : 0;
                    double finalPing = ping >= 0 ? ping : 0;
                    
                    callback.onTestCompleted(finalDownload, finalUpload, finalPing);
                    Log.d(TAG, "onTestCompleted callback called successfully");
                } else {
                    Log.w(TAG, "Callback is null, cannot call onTestCompleted");
                }

            } catch (Exception e) {
                Log.e(TAG, "Critical error during speed test", e);
                if (callback != null) {
                    callback.onTestFailed(e.getMessage());
                    Log.d(TAG, "onTestFailed callback called");
                } else {
                    Log.w(TAG, "Callback is null, cannot call onTestFailed");
                }
            } finally {
                Log.d(TAG, "Speed test execution completed, setting isTestRunning to false");
                isTestRunning.set(false);
            }
        });
    }

    private double testPing() throws IOException {
        long totalPingTime = 0;
        int successfulPings = 0;
        long startTime = System.currentTimeMillis();
        Log.d(TAG, "Starting ping test...");

        for (String serverUrl : TEST_SERVERS) {
            if (!isTestRunning.get()) break;
            
            // Add timeout for entire ping test
            if (System.currentTimeMillis() - startTime > 30000) { // 30 second timeout
                Log.w(TAG, "Ping test timeout reached");
                break;
            }

            try {
                URL url = new URL(serverUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(CONNECTION_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestMethod("HEAD");
                connection.setRequestProperty("User-Agent", "SpeedTracker/1.0");

                // Force IPv4
                if (url.getHost() != null) {
                    InetAddress[] addresses = InetAddress.getAllByName(url.getHost());
                    for (InetAddress address : addresses) {
                        if (address instanceof Inet4Address) {
                            connection.setRequestProperty("Host", url.getHost());
                            break;
                        }
                    }
                }

                long pingStartTime = System.currentTimeMillis();
                connection.connect();
                int responseCode = connection.getResponseCode();
                long endTime = System.currentTimeMillis();

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    long pingTime = endTime - pingStartTime;
                    totalPingTime += pingTime;
                    successfulPings++;
                    Log.d(TAG, "Ping test successful for " + serverUrl + ": " + 
                        String.format("%.2f", pingTime) + "ms");
                }

                connection.disconnect();

            } catch (Exception e) {
                Log.e(TAG, "Ping test failed for " + serverUrl, e);
                continue;
            }
        }

        if (successfulPings == 0) {
            throw new IOException("Failed to get any successful ping results");
        }

        double avgPing = (double) totalPingTime / successfulPings;
        Log.d(TAG, "Ping test finished. Successful pings: " + successfulPings + 
            ", Avg Ping: " + String.format("%.2f", avgPing) + "ms");
        return avgPing;
    }

    public double testDownloadSpeed() throws IOException {
        long totalBytes = 0;
        long startTime = System.currentTimeMillis();
        boolean downloadedAnything = false;
        Log.d(TAG, "Starting download test...");

        for (String serverUrl : TEST_SERVERS) {
            if (!isTestRunning.get()) break;
            
            // Add timeout for entire download test
            if (System.currentTimeMillis() - startTime > 60000) { // 60 second timeout
                Log.w(TAG, "Download test timeout reached");
                break;
            }

            try {
                Log.d(TAG, "Attempting download from: " + serverUrl);
                URL url = new URL(serverUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(CONNECTION_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "SpeedTracker/1.0");

                // Force IPv4
                if (url.getHost() != null) {
                    InetAddress[] addresses = InetAddress.getAllByName(url.getHost());
                    for (InetAddress address : addresses) {
                        if (address instanceof Inet4Address) {
                            connection.setRequestProperty("Host", url.getHost());
                            break;
                        }
                    }
                }

                try (InputStream inputStream = connection.getInputStream()) {
                    byte[] buffer = new byte[BUFFER_SIZE];
                    int bytesRead;
                    long lastUpdateTime = System.currentTimeMillis();
                    long lastBytesRead = 0;

                    while ((bytesRead = inputStream.read(buffer)) != -1 && isTestRunning.get()) {
                        totalBytes += bytesRead;
                        downloadedAnything = true;

                        // Calculate and report progress every 500ms
                        long currentTime = System.currentTimeMillis();
                        if (currentTime - lastUpdateTime >= 500) {
                            double currentSpeed = (totalBytes - lastBytesRead) * 8.0 / 
                                (currentTime - lastUpdateTime) / 1000.0; // Convert to Mbps
                            if (callback != null) {
                                callback.onProgressUpdate(currentSpeed);
                            }
                            Log.d(TAG, "Download progress: " + 
                                String.format("%.2f", currentSpeed) + " Mbps");
                            lastUpdateTime = currentTime;
                            lastBytesRead = totalBytes;
                        }

                        if (totalBytes >= MIN_TEST_BYTES) {
                            break;
                        }
                    }
                }

                connection.disconnect();

                if (totalBytes >= MIN_TEST_BYTES) {
                    break;
                }

            } catch (Exception e) {
                Log.e(TAG, "Download test failed for " + serverUrl, e);
                continue;
            }
        }

        if (!downloadedAnything || totalBytes < MIN_TEST_BYTES) {
            throw new IOException("Failed to download sufficient data for accurate speed test");
        }

        long finalDuration = System.currentTimeMillis() - startTime;
        double finalSpeed = totalBytes * 8.0 / finalDuration / 1000.0; // Convert to Mbps
        Log.d(TAG, "Final download speed: " + String.format("%.2f", finalSpeed) + " Mbps");
        return finalSpeed;
    }

    public double testUploadSpeed() throws IOException {
        long startTime = System.currentTimeMillis();
        long totalBytesUploaded = 0;
        boolean uploadSuccess = false;
        String lastError = null;

        for (String serverUrl : UPLOAD_SERVERS) {
            if (uploadSuccess) break;
            
            try {
                Log.d(TAG, "Attempting upload to: " + serverUrl);
                URL url = new URL(serverUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setConnectTimeout(CONNECTION_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("Content-Type", "application/octet-stream");
                connection.setRequestProperty("Accept", "*/*");
                connection.setRequestProperty("Connection", "keep-alive");
                connection.setRequestProperty("User-Agent", "SpeedTracker/1.0");

                // Force IPv4
                if (url.getHost() != null) {
                    InetAddress[] addresses = InetAddress.getAllByName(url.getHost());
                    for (InetAddress address : addresses) {
                        if (address instanceof Inet4Address) {
                            connection.setRequestProperty("Host", url.getHost());
                            break;
                        }
                    }
                }

                OutputStream outputStream = connection.getOutputStream();
                byte[] buffer = new byte[UPLOAD_CHUNK_SIZE];
                long lastUpdateTime = System.currentTimeMillis();
                long lastBytesUploaded = 0;

                while (System.currentTimeMillis() - startTime < UPLOAD_TEST_DURATION_MS) {
                    outputStream.write(buffer);
                    totalBytesUploaded += buffer.length;

                    // Calculate and report progress every 500ms
                    long currentTime = System.currentTimeMillis();
                    if (currentTime - lastUpdateTime >= 500) {
                        double uploadSpeed = (totalBytesUploaded - lastBytesUploaded) * 8.0 / 
                            (currentTime - lastUpdateTime) / 1000.0; // Convert to Mbps
                        if (callback != null) {
                            callback.onProgressUpdate(uploadSpeed);
                        }
                        lastUpdateTime = currentTime;
                        lastBytesUploaded = totalBytesUploaded;
                    }

                    // Check if we've uploaded enough data
                    if (totalBytesUploaded >= MIN_UPLOAD_BYTES) {
                        uploadSuccess = true;
                        break;
                    }
                }

                outputStream.close();
                connection.disconnect();

                if (uploadSuccess) {
                    double uploadSpeed = totalBytesUploaded * 8.0 / 
                        (System.currentTimeMillis() - startTime) / 1000.0; // Convert to Mbps
                    Log.d(TAG, "Final upload speed: " + String.format("%.2f", uploadSpeed) + " Mbps");
                    if (callback != null) {
                        callback.onUploadComplete(uploadSpeed);
                    }
                    return uploadSpeed;
                }

            } catch (Exception e) {
                lastError = e.getMessage();
                Log.e(TAG, "Upload test failed for " + serverUrl, e);
                continue;
            }
        }

        if (!uploadSuccess) {
            String errorMessage = lastError != null ? 
                "Upload test failed: " + lastError : 
                "Failed to upload sufficient data for accurate speed test";
            Log.e(TAG, errorMessage);
            throw new IOException(errorMessage);
        }
        return 0.0;
    }

    private double calculateSpeed(long bytes, long durationMs) {
        if (durationMs <= 0) return 0.0;
        // Convert bytes to bits, then milliseconds to seconds
        double speedMbps = (bytes * 8.0) / (durationMs / 1000.0) / 1_000_000.0; // Convert to Mbps
        return Math.round(speedMbps * 100.0) / 100.0; // Round to 2 decimal places
    }

    private void saveResult(SpeedTestResult result) {
        if (repository != null) {
            repository.insert(result);
        }
    }

    public interface SpeedTestCallback {
        void onTestStarted();
        void onTestCompleted(double downloadSpeed, double uploadSpeed, double ping);
        void onPingComplete(double pingMs);
        void onDownloadComplete(double speedMbps);
        void onUploadComplete(double speedMbps);
        void onProgressUpdate(double currentSpeedMbps);
        void onTestFailed(String error);
    }
} 