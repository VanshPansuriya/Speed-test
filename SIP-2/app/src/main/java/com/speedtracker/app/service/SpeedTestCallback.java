package com.speedtracker.app.service;

public interface SpeedTestCallback {
    void onTestStarted();
    void onTestCompleted(double downloadSpeed, double uploadSpeed, double ping);
    void onTestFailed(String error);
    void onProgressUpdate(double currentSpeed);
    void onPingComplete(double ping);
    void onDownloadComplete(double downloadSpeed);
    void onUploadComplete(double uploadSpeed);
} 