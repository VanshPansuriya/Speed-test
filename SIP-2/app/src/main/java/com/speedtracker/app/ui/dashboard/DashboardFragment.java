package com.speedtracker.app.ui.dashboard;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.IBinder;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.speedtracker.app.R;
import com.speedtracker.app.databinding.FragmentDashboardBinding;
import com.speedtracker.app.service.SpeedTestService;
import com.speedtracker.app.viewmodel.HistoryViewModel;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.List;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.text.DecimalFormat;
import java.util.Locale;

public class DashboardFragment extends Fragment implements SpeedTestService.SpeedTestCallback {
    private static final String TAG = "DashboardFragment";
    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;
    private SpeedTestService speedTestService;
    private ExecutorService executorService;
    private boolean isTestRunning = false;
    private boolean isServiceBound = false;
    private final DecimalFormat speedFormat = new DecimalFormat("0.00");
    private final DecimalFormat pingFormat = new DecimalFormat("0");
    private TextView downloadSpeedText;
    private TextView uploadSpeedText;
    private TextView pingText;
    private Button startTestButton;
    private Button stopTestButton;
    private View progressBar;
    private HistoryViewModel historyViewModel;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            SpeedTestService.LocalBinder binder = (SpeedTestService.LocalBinder) service;
            speedTestService = binder.getService();
            isServiceBound = true;
            speedTestService.setCallback(DashboardFragment.this);
            Log.d(TAG, "Service connected and callback set");
            updateUIState(false);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            speedTestService = null;
            isServiceBound = false;
            Log.d(TAG, "Service disconnected");
            resetSpeedDisplay(); // Reset UI on service disconnection
            updateUIState(false);
        }
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        executorService = Executors.newSingleThreadExecutor();
        historyViewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
        setupViews();
        bindSpeedTestService();
        observeNetworkInfo();
        viewModel.updateNetworkInfo(); // Request initial network info update from ViewModel
        resetSpeedDisplay(); // Initialize speed display
    }

    private void setupViews() {
        downloadSpeedText = binding.textDownloadSpeed;
        uploadSpeedText = binding.textUploadSpeed;
        pingText = binding.textPing;
        startTestButton = binding.buttonStartTest;
        stopTestButton = binding.buttonStopTest;
        progressBar = binding.progressBar;
        startTestButton.setOnClickListener(v -> startSpeedTest());
        stopTestButton.setOnClickListener(v -> stopSpeedTest());
        
        // Temporary debug button to test callbacks
        startTestButton.setOnLongClickListener(v -> {
            if (isServiceBound && speedTestService != null) {
                Log.d(TAG, "Testing callbacks manually");
                speedTestService.testCallbacks();
                return true;
            }
            return false;
        });
        
        // Long press on stop button to run local test
        stopTestButton.setOnLongClickListener(v -> {
            if (isServiceBound && speedTestService != null) {
                Log.d(TAG, "Running local test");
                updateUIState(true);
                onTestStarted();
                speedTestService.runLocalTest();
                return true;
            }
            return false;
        });
        
        updateUIState(false);
    }

    private void bindSpeedTestService() {
        Intent intent = new Intent(requireContext(), SpeedTestService.class);
        requireContext().startService(intent); // Start the service first
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
        Log.d(TAG, "Binding to service");
    }

    private void startSpeedTest() {
        if (isServiceBound && speedTestService != null) {
            Log.d(TAG, "Starting speed test");
            updateUIState(true);
            onTestStarted(); // Manually call onTestStarted to set "Testing..."
            speedTestService.startTest();
            Log.d(TAG, "startTest() called on service");
        } else {
            Log.e(TAG, "Cannot start test - service not bound or null. isServiceBound: " + isServiceBound + ", speedTestService: " + (speedTestService != null));
            Toast.makeText(requireContext(), "Service not ready. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopSpeedTest() {
        if (isServiceBound && speedTestService != null) {
            speedTestService.stopTest();
            updateUIState(false);
            Toast.makeText(requireContext(), "Speed test stopped", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Speed test manually stopped");
        }
    }

    private void updateUIState(boolean isTesting) {
        startTestButton.setEnabled(!isTesting);
        stopTestButton.setEnabled(isTesting);
        progressBar.setVisibility(isTesting ? View.VISIBLE : View.GONE);
    }

    private void resetSpeedDisplay() {
        requireActivity().runOnUiThread(() -> {
            binding.textDownloadSpeed.setText("-- Mbps");
            binding.textUploadSpeed.setText("-- Mbps");
            binding.textPing.setText("-- ms");
            binding.textCurrentSpeed.setText("-- Mbps");
            Log.d(TAG, "Speed display reset.");
        });
    }

    @Override
    public void onTestStarted() {
        requireActivity().runOnUiThread(() -> {
            binding.textDownloadSpeed.setText("Testing...");
            binding.textUploadSpeed.setText("Testing...");
            binding.textPing.setText("Testing...");
            binding.textCurrentSpeed.setText("Testing...");
            Log.d(TAG, "Speed test started callback");
        });
    }

    @Override
    public void onTestCompleted(double downloadSpeed, double uploadSpeed, double ping) {
        requireActivity().runOnUiThread(() -> {
            try {
                Log.d(TAG, "onTestCompleted called with - Download: " + downloadSpeed + 
                    " Mbps, Upload: " + uploadSpeed + " Mbps, Ping: " + ping + " ms");
                
                updateUIState(false);
                
                // Save the test results
                if (viewModel != null) {
                    viewModel.saveSpeedTestResult(downloadSpeed, uploadSpeed, (int) ping);
                    Log.d(TAG, "Saved speed test results to history");
                } else {
                    Log.w(TAG, "ViewModel is null, cannot save results");
                }
                
                // Update the UI with results
                if (downloadSpeedText != null) {
                    downloadSpeedText.setText(String.format(Locale.getDefault(), "%.2f Mbps", downloadSpeed));
                } else {
                    Log.w(TAG, "downloadSpeedText is null");
                }
                
                if (uploadSpeedText != null) {
                    uploadSpeedText.setText(String.format(Locale.getDefault(), "%.2f Mbps", uploadSpeed));
                } else {
                    Log.w(TAG, "uploadSpeedText is null");
                }
                
                if (pingText != null) {
                    pingText.setText(String.format(Locale.getDefault(), "%.0f ms", ping));
                } else {
                    Log.w(TAG, "pingText is null");
                }
                
                Toast.makeText(requireContext(), "Speed test completed", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "Speed test completed callback - UI updated successfully");
            } catch (Exception e) {
                Log.e(TAG, "Error in onTestCompleted", e);
                Toast.makeText(requireContext(), "Error updating UI: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onTestFailed(String error) {
        requireActivity().runOnUiThread(() -> {
            updateUIState(false);
            resetSpeedDisplay(); // Reset UI on error
            Toast.makeText(requireContext(), "Speed test failed: " + error, Toast.LENGTH_LONG).show();
            Log.e(TAG, "Speed test error: " + error);
        });
    }

    @Override
    public void onProgressUpdate(double currentSpeed) {
        requireActivity().runOnUiThread(() -> {
            String speedText = String.format(Locale.getDefault(), "%.2f Mbps", currentSpeed);
            binding.textCurrentSpeed.setText(speedText);
            Log.d(TAG, "Progress update: " + speedText);
        });
    }

    @Override
    public void onPingComplete(double ping) {
        requireActivity().runOnUiThread(() -> {
            if (ping >= 0) {
                String pingText = String.format(Locale.getDefault(), "%.0f ms", ping);
                this.pingText.setText(pingText);
                Log.d(TAG, "Ping result: " + pingText);
            } else {
                this.pingText.setText("Error");
                Log.e(TAG, "Ping test failed: result < 0");
            }
        });
    }

    @Override
    public void onDownloadComplete(double downloadSpeed) {
        requireActivity().runOnUiThread(() -> {
            String speedText = String.format(Locale.getDefault(), "%.2f Mbps", downloadSpeed);
            binding.textDownloadSpeed.setText(speedText);
            Log.d(TAG, "Download result: " + speedText);
        });
    }

    @Override
    public void onUploadComplete(double uploadSpeed) {
        requireActivity().runOnUiThread(() -> {
            String speedText = String.format(Locale.getDefault(), "%.2f Mbps", uploadSpeed);
            binding.textUploadSpeed.setText(speedText);
            Log.d(TAG, "Upload result: " + speedText);
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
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

    private void observeNetworkInfo() {
        viewModel.getNetworkInfo().observe(getViewLifecycleOwner(), networkInfo -> {
            if (networkInfo != null) {
                binding.textNetworkType.setText(networkInfo.getNetworkType());
                binding.textNetworkName.setText(networkInfo.getNetworkName());
                binding.textIpAddress.setText(networkInfo.getIpAddress());
                binding.textSignalStrength.setText(networkInfo.getSignalStrength());
                Log.d(TAG, "Network info updated: " + networkInfo.getNetworkType() + ", " + networkInfo.getNetworkName());
            } else {
                Log.d(TAG, "Network info is null");
                binding.textNetworkType.setText("No Network");
                binding.textNetworkName.setText("-");
                binding.textIpAddress.setText("-");
                binding.textSignalStrength.setText("-");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (isServiceBound) {
            try {
                requireContext().unbindService(serviceConnection);
                isServiceBound = false;
                Log.d(TAG, "Service unbound");
            } catch (IllegalArgumentException e) {
                Log.e(TAG, "Error unbinding service", e);
            }
        }
        if (speedTestService != null) {
            speedTestService.setCallback(null);
            speedTestService = null;
        }
        binding = null;
    }
} 