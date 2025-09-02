package com.speedtracker.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "speed_test_results")
public class SpeedTestResult {
    @PrimaryKey(autoGenerate = true)
    private long id;

    private long timestamp;
    private double downloadSpeed;
    private double uploadSpeed;
    private int ping;
    private int jitter;
    private String networkType;
    private String networkName;
    private String ipAddress;
    private int signalStrength;

    public SpeedTestResult(long timestamp, double downloadSpeed, double uploadSpeed, 
                         int ping, int jitter, String networkType, String networkName,
                         String ipAddress, int signalStrength) {
        this.timestamp = timestamp;
        this.downloadSpeed = downloadSpeed;
        this.uploadSpeed = uploadSpeed;
        this.ping = ping;
        this.jitter = jitter;
        this.networkType = networkType;
        this.networkName = networkName;
        this.ipAddress = ipAddress;
        this.signalStrength = signalStrength;
    }

    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public double getDownloadSpeed() { return downloadSpeed; }
    public void setDownloadSpeed(double downloadSpeed) { this.downloadSpeed = downloadSpeed; }
    
    public double getUploadSpeed() { return uploadSpeed; }
    public void setUploadSpeed(double uploadSpeed) { this.uploadSpeed = uploadSpeed; }
    
    public int getPing() { return ping; }
    public void setPing(int ping) { this.ping = ping; }
    
    public int getJitter() { return jitter; }
    public void setJitter(int jitter) { this.jitter = jitter; }
    
    public String getNetworkType() { return networkType; }
    public void setNetworkType(String networkType) { this.networkType = networkType; }
    
    public String getNetworkName() { return networkName; }
    public void setNetworkName(String networkName) { this.networkName = networkName; }
    
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    
    public int getSignalStrength() { return signalStrength; }
    public void setSignalStrength(int signalStrength) { this.signalStrength = signalStrength; }
} 