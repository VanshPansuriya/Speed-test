package com.speedtracker.app.ui.history;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.speedtracker.app.R;
import com.speedtracker.app.databinding.FragmentHistoryBinding;
import com.speedtracker.app.database.SpeedTestResult;
import com.speedtracker.app.ui.history.HistoryViewModel;

public class HistoryFragment extends Fragment implements SpeedTestAdapter.OnSpeedTestClickListener {
    private FragmentHistoryBinding binding;
    private HistoryViewModel viewModel;
    private SpeedTestAdapter adapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            viewModel = new ViewModelProvider(this).get(HistoryViewModel.class);
        } catch (Exception e) {
            // Log error for debugging
            android.util.Log.e("HistoryFragment", "Error initializing history view", e);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                           @Nullable Bundle savedInstanceState) {
        binding = FragmentHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (viewModel == null) {
            Toast.makeText(requireContext(), "History view not available", Toast.LENGTH_LONG).show();
            return;
        }
        setupRecyclerView();
        observeSpeedTests();
    }

    private void setupRecyclerView() {
        try {
            adapter = new SpeedTestAdapter(this);
            binding.historyRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
            binding.historyRecyclerView.setAdapter(adapter);
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Error setting up history view: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }



    private void observeSpeedTests() {
        viewModel.getAllSpeedTests().observe(getViewLifecycleOwner(), results -> {
            if (results != null) {
                adapter.submitList(results);
                binding.emptyView.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
            } else {
                binding.emptyView.setVisibility(View.VISIBLE);
            }
        });
        
        // Observe error state
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null && !error.isEmpty()) {
                Toast.makeText(requireContext(), error, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onSpeedTestClick(SpeedTestResult result) {
        // TODO: Show detailed view
        Toast.makeText(requireContext(), 
            String.format("Download: %.2f Mbps\nUpload: %.2f Mbps\nPing: %d ms",
                result.getDownloadSpeed(), result.getUploadSpeed(), result.getPing()),
            Toast.LENGTH_LONG).show();
    }

    @Override
    public void onSpeedTestLongClick(SpeedTestResult result) {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Delete Speed Test")
            .setMessage("Are you sure you want to delete this speed test?")
            .setPositiveButton("Delete", (dialog, which) -> viewModel.delete(result))
            .setNegativeButton("Cancel", null)
            .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
} 