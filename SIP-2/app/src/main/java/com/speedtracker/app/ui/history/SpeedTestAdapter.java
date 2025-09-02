package com.speedtracker.app.ui.history;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.speedtracker.app.databinding.ItemSpeedTestBinding;
import com.speedtracker.app.database.SpeedTestResult;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SpeedTestAdapter extends ListAdapter<SpeedTestResult, SpeedTestAdapter.SpeedTestViewHolder> {
    private final OnSpeedTestClickListener listener;

    public interface OnSpeedTestClickListener {
        void onSpeedTestClick(SpeedTestResult result);
        void onSpeedTestLongClick(SpeedTestResult result);
    }

    public SpeedTestAdapter(OnSpeedTestClickListener listener) {
        super(new SpeedTestDiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public SpeedTestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSpeedTestBinding binding = ItemSpeedTestBinding.inflate(
            LayoutInflater.from(parent.getContext()), parent, false);
        return new SpeedTestViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SpeedTestViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class SpeedTestViewHolder extends RecyclerView.ViewHolder {
        private final ItemSpeedTestBinding binding;
        private final SimpleDateFormat dateFormat;

        SpeedTestViewHolder(ItemSpeedTestBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onSpeedTestClick(getItem(position));
                }
            });

            itemView.setOnLongClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onSpeedTestLongClick(getItem(position));
                    return true;
                }
                return false;
            });
        }

        void bind(SpeedTestResult result) {
            if (result == null) return;
            
            try {
                binding.downloadSpeed.setText(String.format("%.2f Mbps", result.getDownloadSpeed()));
                binding.uploadSpeed.setText(String.format("%.2f Mbps", result.getUploadSpeed()));
                binding.ping.setText(String.format("%d ms", result.getPing()));
                binding.testDate.setText(dateFormat.format(new Date(result.getTimestamp())));
            } catch (Exception e) {
                android.util.Log.e("SpeedTestAdapter", "Error binding data", e);
            }
        }
    }

    private static class SpeedTestDiffCallback extends DiffUtil.ItemCallback<SpeedTestResult> {
        @Override
        public boolean areItemsTheSame(@NonNull SpeedTestResult oldItem, @NonNull SpeedTestResult newItem) {
            if (oldItem == null || newItem == null) return false;
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull SpeedTestResult oldItem, @NonNull SpeedTestResult newItem) {
            if (oldItem == null || newItem == null) return false;
            return oldItem.getDownloadSpeed() == newItem.getDownloadSpeed() &&
                   oldItem.getUploadSpeed() == newItem.getUploadSpeed() &&
                   oldItem.getPing() == newItem.getPing() &&
                   oldItem.getTimestamp() == newItem.getTimestamp();
        }
    }
} 