package com.speedtracker.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.speedtracker.app.MainActivity;
import com.speedtracker.app.R;

public class SpeedMonitorService extends Service {
    private static final String CHANNEL_ID = "SpeedMonitorChannel";
    private static final int NOTIFICATION_ID = 1;
    private NotificationManager manager;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, createNotification("Monitoring network speed..."));
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Speed Monitor",
                NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Shows current network speed");
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private Notification createNotification(String content) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Speed Tracker")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_speed)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build();
    }

    public void updateNotification(String content) {
        if (manager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_GRANTED) {
                    manager.notify(NOTIFICATION_ID, createNotification(content));
                }
            } else {
                manager.notify(NOTIFICATION_ID, createNotification(content));
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
    }
} 