package com.verity.app.ui.scanner;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.verity.app.databinding.BottomSheetDebateReplayBinding;
import com.verity.app.domain.model.VerificationResult;

public class DebateReplayBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetDebateReplayBinding binding;
    private VerificationResult result;
    private int stage = 0;

    public static DebateReplayBottomSheet newInstance(VerificationResult result) {
        DebateReplayBottomSheet sheet = new DebateReplayBottomSheet();
        sheet.result = result;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetDebateReplayBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (result == null) {
            dismiss();
            return;
        }
        renderStage();

        binding.btnDebatePrev.setOnClickListener(v -> {
            if (stage > 0) {
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
                stage--;
                renderStage();
            }
        });
        binding.btnDebateNext.setOnClickListener(v -> {
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);
            if (stage < 3) {
                stage++;
                renderStage();
            } else {
                dismiss();
            }
        });
    }

    private void renderStage() {
        binding.progressDebateStage.setProgress(stage + 1, true);
        binding.btnDebatePrev.setEnabled(stage > 0);
        binding.btnDebateNext.setText(stage < 3 ? "Next Turn" : "Done");

        String speaker;
        String body;
        if (stage == 0) {
            speaker = "1/4 • Claim & Lens (" + result.getLensUsed().getDisplayName() + ")";
            body = result.getClaimText();
        } else if (stage == 1) {
            speaker = "2/4 • Pro-Agent (Supporting Evidence)";
            body = result.getProArguments() != null && !result.getProArguments().isEmpty()
                    ? "• " + String.join("\n• ", result.getProArguments())
                    : "No strong corroborating evidence from whitelisted sources was found.";
        } else if (stage == 2) {
            speaker = "3/4 • Con-Agent (Counter-Evidence & Red Flags)";
            StringBuilder sb = new StringBuilder();
            if (result.getConArguments() != null && !result.getConArguments().isEmpty()) {
                sb.append("• ").append(String.join("\n• ", result.getConArguments()));
            }
            if (result.getRedFlags() != null && !result.getRedFlags().isEmpty()) {
                if (sb.length() > 0) sb.append("\n\n");
                sb.append("Red Flags:\n• ").append(String.join("\n• ", result.getRedFlags()));
            }
            body = sb.length() > 0 ? sb.toString() : "No manipulation triggers detected.";
        } else {
            speaker = "4/4 • Judge Calibration (" + result.getVerdict().getDisplayLabel() + ")";
            body = "Credibility Score: " + result.getScore() + "/100\nEvidence Confidence: "
                    + result.getEvidenceConfidence() + "%\n\n" + result.getSummary();
        }

        binding.tvDebateSpeaker.setText(speaker);
        binding.tvDebateBody.setAlpha(0f);
        binding.tvDebateBody.setText(body);
        binding.tvDebateBody.animate().alpha(1f).setDuration(260).start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
