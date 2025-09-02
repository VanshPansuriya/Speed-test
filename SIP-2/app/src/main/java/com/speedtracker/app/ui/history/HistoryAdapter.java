package com.speedtracker.app.ui.history;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.speedtracker.app.database.SpeedTestResult;
import com.speedtracker.app.databinding.ItemSpeedTestBinding;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryAdapter extends ListAdapter<SpeedTestResult, HistoryAdapter.HistoryViewHolder> {

    public HistoryAdapter() {
        super(new DiffUtil.ItemCallback<SpeedTestResult>() {
            @Override
            public boolean areItemsTheSame(@NonNull SpeedTestResult oldItem, 
                                         @NonNull SpeedTestResult newItem) {
                return oldItem.getId() == newItem.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull SpeedTestResult oldItem, 
                                            @NonNull SpeedTestResult newItem) {
                return oldItem.getTimestamp() == newItem.getTimestamp() &&
                       oldItem.getDownloadSpeed() == newItem.getDownloadSpeed() &&
                       oldItem.getUploadSpeed() == newItem.getUploadSpeed() &&
                       oldItem.getPing() == newItem.getPing() &&
                       oldItem.getNetworkType().equals(newItem.getNetworkType());
            }
        });
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSpeedTestBinding binding = ItemSpeedTestBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new HistoryViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final ItemSpeedTestBinding binding;
        private final SimpleDateFormat dateFormat;

        public HistoryViewHolder(ItemSpeedTestBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        }

        public void bind(SpeedTestResult result) {
            if (result == null) return;

            // Format date
            String date = dateFormat.format(new Date(result.getTimestamp()));
            binding.testDate.setText(date);

            // Format speeds
            binding.downloadSpeed.setText(String.format(Locale.getDefault(), "%.1f Mbps", result.getDownloadSpeed()));
            binding.uploadSpeed.setText(String.format(Locale.getDefault(), "%.1f Mbps", result.getUploadSpeed()));
            binding.ping.setText(String.format(Locale.getDefault(), "%d ms", result.getPing()));
            
            // Format network info
            String networkType = result.getNetworkType() != null ? result.getNetworkType() : "Unknown";
            String networkName = result.getNetworkName() != null ? result.getNetworkName() : "Unknown";
            String networkInfo = String.format("%s - %s", networkType, networkName);
            binding.networkInfo.setText(networkInfo);
        }
    }
} 