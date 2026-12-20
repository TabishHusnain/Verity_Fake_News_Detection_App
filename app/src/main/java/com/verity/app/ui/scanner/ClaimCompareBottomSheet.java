package com.verity.app.ui.scanner;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import com.verity.app.data.ai.VerificationCoordinator;
import com.verity.app.databinding.BottomSheetClaimCompareBinding;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClaimCompareBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetClaimCompareBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static ClaimCompareBottomSheet newInstance() {
        return new ClaimCompareBottomSheet();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetClaimCompareBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.etCompareClaimA.setText("Central bank keeps benchmark interest rate steady at 4.5% this quarter.");
        binding.etCompareClaimB.setText("URGENT LEAK: Banks freezing all savings accounts TONIGHT, share to 10 groups!");

        binding.btnRunCompare.setOnClickListener(v -> runShowdown());
    }

    private void runShowdown() {
        String a = binding.etCompareClaimA.getText() != null ? binding.etCompareClaimA.getText().toString().trim() : "";
        String b = binding.etCompareClaimB.getText() != null ? binding.etCompareClaimB.getText().toString().trim() : "";
        if (a.isEmpty() || b.isEmpty()) {
            Snackbar.make(binding.getRoot(), "Enter both Claim A and Claim B.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        binding.progressCompare.setVisibility(View.VISIBLE);
        binding.btnRunCompare.setEnabled(false);

        executor.execute(() -> {
            try {
                VerificationCoordinator coordinator = new VerificationCoordinator();
                VerificationResult resA = coordinator.executeVerification(
                        requireContext(), new VerificationRequest(a, VerificationLens.GENERAL));
                VerificationResult resB = coordinator.executeVerification(
                        requireContext(), new VerificationRequest(b, VerificationLens.GENERAL));

                mainHandler.post(() -> {
                    if (binding == null) return;
                    binding.progressCompare.setVisibility(View.GONE);
                    binding.btnRunCompare.setEnabled(true);
                    binding.compareResultsRow.setVisibility(View.VISIBLE);
                    binding.tvCompareWinner.setVisibility(View.VISIBLE);

                    binding.tvCompareScoreA.setText(resA.getScore() + "/100");
                    binding.tvCompareVerdictA.setText(resA.getVerdict().getDisplayLabel()
                            + "\nConfidence: " + resA.getEvidenceConfidence() + "%");

                    binding.tvCompareScoreB.setText(resB.getScore() + "/100");
                    binding.tvCompareVerdictB.setText(resB.getVerdict().getDisplayLabel()
                            + "\nConfidence: " + resB.getEvidenceConfidence() + "%");

                    if (resA.getScore() > resB.getScore()) {
                        binding.tvCompareWinner.setText("Winner: Claim A is more credible (+"
                                + (resA.getScore() - resB.getScore()) + " pts)");
                    } else if (resB.getScore() > resA.getScore()) {
                        binding.tvCompareWinner.setText("Winner: Claim B is more credible (+"
                                + (resB.getScore() - resA.getScore()) + " pts)");
                    } else {
                        binding.tvCompareWinner.setText("Tie: Both claims scored " + resA.getScore() + "/100");
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (binding == null) return;
                    binding.progressCompare.setVisibility(View.GONE);
                    binding.btnRunCompare.setEnabled(true);
                    Snackbar.make(binding.getRoot(),
                            e.getMessage() != null ? e.getMessage() : "Comparison failed.",
                            Snackbar.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        executor.shutdownNow();
        binding = null;
    }
}
