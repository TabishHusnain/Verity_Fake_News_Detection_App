package com.verity.app.ui.radar;

import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.snackbar.Snackbar;
import com.verity.app.R;
import com.verity.app.databinding.FragmentRadarBinding;
import com.verity.app.domain.model.CibAnalysisResult;
import com.verity.app.ui.main.MainActivity;
import com.verity.app.ui.main.SharedNavigationViewModel;

public class RadarFragment extends Fragment {

    private FragmentRadarBinding binding;
    private RadarViewModel viewModel;
    private SharedNavigationViewModel sharedNavViewModel;
    private RumorRadarAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRadarBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(RadarViewModel.class);
        sharedNavViewModel = new ViewModelProvider(requireActivity()).get(SharedNavigationViewModel.class);

        adapter = new RumorRadarAdapter(item -> {
            String claim = item.title + (item.summary != null && !item.summary.isEmpty() ? "\n" + item.summary : "");
            sharedNavViewModel.postClaimToScan(claim);
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).navigateToScanner();
            }
        });

        binding.rvRadarFeed.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRadarFeed.setAdapter(adapter);

        binding.swipeRadar.setOnRefreshListener(() -> viewModel.refreshFeeds());
        binding.btnAnalyzeCib.setOnClickListener(v -> {
            String query = binding.etCibInput.getText() != null ? binding.etCibInput.getText().toString().trim() : "";
            if (query.isEmpty()) {
                Snackbar.make(binding.getRoot(), "Paste a URL or viral forward first.", Snackbar.LENGTH_SHORT).show();
                return;
            }
            viewModel.analyzeCib(query);
        });

        viewModel.observeRadarFeed().observe(getViewLifecycleOwner(), list -> adapter.submitList(list));
        viewModel.observeRefreshing().observe(getViewLifecycleOwner(), refreshing ->
                binding.swipeRadar.setRefreshing(Boolean.TRUE.equals(refreshing)));
        viewModel.observeCibLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressCibLoading.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));
        viewModel.observeCibResult().observe(getViewLifecycleOwner(), this::renderCibResult);

        viewModel.refreshFeeds();
    }

    private void renderCibResult(CibAnalysisResult res) {
        if (res == null) return;
        binding.cibResultContainer.setVisibility(View.VISIBLE);
        int score = res.getCoordinatedScore();
        binding.tvCibScoreLabel.setText(score + "% Risk");

        int colorRes = score >= 65 ? R.color.verdict_false
                : (score >= 40 ? R.color.verdict_misleading : R.color.verdict_verified);
        binding.meterCibAmplification.setIndicatorColor(ContextCompat.getColor(requireContext(), colorRes));

        ObjectAnimator anim = ObjectAnimator.ofInt(binding.meterCibAmplification, "progress", 0, score);
        anim.setDuration(750);
        anim.start();

        binding.tvCibSummary.setText(res.getSummary());
        StringBuilder sb = new StringBuilder();
        for (String sig : res.getSignals()) {
            sb.append("• ").append(sig).append("\n");
        }
        binding.tvCibSignals.setText(sb.toString().trim());
        binding.claimLineageGraphView.setMetrics(
                res.getGdeltArticleCount(),
                res.getGdeltUniqueDomains(),
                res.getHnHitCount(),
                res.getChainForwardMatches().size()
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
