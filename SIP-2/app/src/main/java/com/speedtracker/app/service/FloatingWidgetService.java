package com.speedtracker.app.service;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import com.speedtracker.app.R;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

public class FloatingWidgetService extends Service {
    private WindowManager windowManager;
    private View floatingView;
    private TextView speedTextView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private SpeedTestService speedTestService;
    private boolean isBound = false;
    
    private int initialX, initialY;
    private float initialTouchX, initialTouchY;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            SpeedTestService.LocalBinder binder = (SpeedTestService.LocalBinder) service;
            speedTestService = binder.getService();
            isBound = true;
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            speedTestService = null;
            isBound = false;
        }
    };
    
    private final Runnable speedCheckRunnable = new Runnable() {
        @Override
        public void run() {
            if (isRunning.get() && isBound) {
                checkSpeed();
                handler.postDelayed(this, 5000); // Update every 5 seconds
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        createFloatingWidget();
        bindSpeedTestService();
    }

    private void bindSpeedTestService() {
        Intent intent = new Intent(this, SpeedTestService.class);
        bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!isRunning.get()) {
            isRunning.set(true);
            handler.post(speedCheckRunnable);
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isRunning.set(false);
        handler.removeCallbacks(speedCheckRunnable);
        if (isBound) {
            unbindService(serviceConnection);
            isBound = false;
        }
        if (floatingView != null) {
            windowManager.removeView(floatingView);
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createFloatingWidget() {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 0;
        params.y = 100;

        LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        floatingView = inflater.inflate(R.layout.layout_floating_widget, null);
        speedTextView = floatingView.findViewById(R.id.speed_text);

        // Make the widget draggable
        floatingView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialX = params.x;
                    initialY = params.y;
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    return true;

                case MotionEvent.ACTION_MOVE:
                    params.x = initialX + (int) (event.getRawX() - initialTouchX);
                    params.y = initialY + (int) (event.getRawY() - initialTouchY);
                    windowManager.updateViewLayout(floatingView, params);
                    return true;
            }
            return false;
        });

        windowManager.addView(floatingView, params);
    }

    private void checkSpeed() {
        if (!isBound || speedTestService == null) {
            return;
        }

        new Thread(() -> {
            try {
                double downloadSpeed = speedTestService.testDownloadSpeed();
                double uploadSpeed = speedTestService.testUploadSpeed();
                
                String speedText = String.format("↓ %.1f Mbps\n↑ %.1f Mbps",
                    downloadSpeed, uploadSpeed);
                
                handler.post(() -> speedTextView.setText(speedText));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }
} 