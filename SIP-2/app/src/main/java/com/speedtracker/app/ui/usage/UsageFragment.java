package com.speedtracker.app.ui.usage;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.speedtracker.app.databinding.FragmentUsageBinding;
import java.text.DecimalFormat;

public class UsageFragment extends Fragment {
    private FragmentUsageBinding binding;
    private UsageViewModel viewModel;
    private Handler handler;
    private static final int UPDATE_INTERVAL_MS = 1000; // Update every second
    private final DecimalFormat decimalFormat = new DecimalFormat("#.##");

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(UsageViewModel.class);
        handler = new Handler(Looper.getMainLooper());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        binding = FragmentUsageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupViews();
        observeViewModel();
        startPeriodicUpdates();
    }

    private void setupViews() {
        // Initialize views with current values
        updateUsageTexts();
    }

    private void observeViewModel() {
        viewModel.getTotalRxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
        viewModel.getTotalTxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
        viewModel.getMobileRxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
        viewModel.getMobileTxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
        viewModel.getWifiRxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
        viewModel.getWifiTxBytes().observe(getViewLifecycleOwner(), bytes -> updateUsageTexts());
    }

    private void updateUsageTexts() {
        if (binding == null) return;

        // Update total usage
        Long totalRx = viewModel.getTotalRxBytes().getValue();
        Long totalTx = viewModel.getTotalTxBytes().getValue();
        if (totalRx != null && totalTx != null) {
            String totalText = String.format("↓ %s MB/s\n↑ %s MB/s",
                decimalFormat.format(totalRx / (1024.0 * 1024.0)),
                decimalFormat.format(totalTx / (1024.0 * 1024.0)));
            binding.textTotalUsage.setText(totalText);
        }

        // Update mobile usage
        Long mobileRx = viewModel.getMobileRxBytes().getValue();
        Long mobileTx = viewModel.getMobileTxBytes().getValue();
        if (mobileRx != null && mobileTx != null) {
            String mobileText = String.format("↓ %s MB/s\n↑ %s MB/s",
                decimalFormat.format(mobileRx / (1024.0 * 1024.0)),
                decimalFormat.format(mobileTx / (1024.0 * 1024.0)));
            binding.textMobileUsage.setText(mobileText);
        }

        // Update WiFi usage
        Long wifiRx = viewModel.getWifiRxBytes().getValue();
        Long wifiTx = viewModel.getWifiTxBytes().getValue();
        if (wifiRx != null && wifiTx != null) {
            String wifiText = String.format("↓ %s MB/s\n↑ %s MB/s",
                decimalFormat.format(wifiRx / (1024.0 * 1024.0)),
                decimalFormat.format(wifiTx / (1024.0 * 1024.0)));
            binding.textWifiUsage.setText(wifiText);
        }
    }

    private void startPeriodicUpdates() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isAdded() && viewModel != null) {
                    viewModel.updateUsageStats();
                    handler.postDelayed(this, UPDATE_INTERVAL_MS);
                }
            }
        }, UPDATE_INTERVAL_MS);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        binding = null;
    }
} 