package com.verity.app.ui.reader;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.verity.app.R;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.data.remote.WikipediaClient;
import com.verity.app.databinding.BottomSheetSourceDossierBinding;
import com.verity.app.domain.model.EvidenceItem;
import com.verity.app.domain.model.VerificationLens;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SourceDossierBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_URL = "arg_url";
    private BottomSheetSourceDossierBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static SourceDossierBottomSheet newInstance(String url) {
        SourceDossierBottomSheet sheet = new SourceDossierBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_URL, url);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetSourceDossierBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String url = getArguments() != null ? getArguments().getString(ARG_URL, "") : "";
        String host = DomainCredibilityRegistry.extractHost(url);
        String tier = DomainCredibilityRegistry.classifyDomain(host);

        binding.tvDossierDomain.setText(host.isEmpty() ? url : host);
        bindTierStyle(tier);

        StringBuilder lensInfo = new StringBuilder();
        lensInfo.append("Health Lens Authority: ")
                .append(DomainCredibilityRegistry.isAuthoritativeForLens(host, VerificationLens.HEALTH_MEDICAL) ? "Yes" : "Standard")
                .append(" • Finance/Elections Authority: ")
                .append(DomainCredibilityRegistry.isAuthoritativeForLens(host, VerificationLens.ELECTIONS_POLICY) ? "Yes" : "Standard");
        binding.tvDossierLensNote.setText(lensInfo.toString());

        binding.btnDossierClose.setOnClickListener(v -> dismiss());

        executor.execute(() -> {
            String query = host.replace(".com", "").replace(".org", "").replace(".gov", "").replace(".", " ");
            List<EvidenceItem> wiki = new WikipediaClient().fetchReferenceContext(query);
            mainHandler.post(() -> {
                if (binding == null) return;
                binding.progressDossier.setVisibility(View.GONE);
                if (!wiki.isEmpty()) {
                    binding.tvDossierWikiSummary.setText(wiki.get(0).getTitle() + ":\n" + wiki.get(0).getSnippet());
                } else {
                    binding.tvDossierWikiSummary.setText("No Wikipedia publisher profile found for \"" + host + "\". Verify claims independently.");
                }
            });
        });
    }

    private void bindTierStyle(String tier) {
        int colorRes = R.color.verdict_insufficient;
        int bgRes = R.color.verdict_insufficient_bg;
        String label = "Neutral / Unrated Domain";
        if (DomainCredibilityRegistry.TIER_HIGH.equals(tier)) {
            colorRes = R.color.verdict_verified;
            bgRes = R.color.verdict_verified_bg;
            label = "High-Credibility / Institutional Source";
        } else if (DomainCredibilityRegistry.TIER_FACT_CHECK.equals(tier)) {
            colorRes = R.color.verdict_verified;
            bgRes = R.color.verdict_verified_bg;
            label = "Verified Fact-Checking Organization";
        } else if (DomainCredibilityRegistry.TIER_SATIRE.equals(tier)) {
            colorRes = R.color.verdict_satire;
            bgRes = R.color.verdict_satire_bg;
            label = "Known Satire / Parody Publication";
        } else if (DomainCredibilityRegistry.TIER_LOW.equals(tier)) {
            colorRes = R.color.verdict_false;
            bgRes = R.color.verdict_false_bg;
            label = "Low-Credibility / Misinformation Risk";
        }
        binding.tvDossierTier.setText(label);
        binding.tvDossierTier.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
        binding.tvDossierTier.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), bgRes));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        executor.shutdownNow();
        binding = null;
    }
}
