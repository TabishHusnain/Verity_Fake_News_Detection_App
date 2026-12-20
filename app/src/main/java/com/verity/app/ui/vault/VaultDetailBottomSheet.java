package com.verity.app.ui.vault;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.verity.app.R;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.databinding.BottomSheetVaultDetailBinding;
import com.verity.app.domain.model.VerdictType;

public class VaultDetailBottomSheet extends BottomSheetDialogFragment {

    public interface OnDetailActionListener {
        void onSaveEdits(VerificationVaultEntity entity, String notes, String tags, boolean bookmarked);
        void onReverifyRequested(String claimText);
    }

    private BottomSheetVaultDetailBinding binding;
    private VerificationVaultEntity entity;
    private OnDetailActionListener listener;
    private boolean bookmarked;

    public static VaultDetailBottomSheet newInstance(VerificationVaultEntity entity, OnDetailActionListener listener) {
        VaultDetailBottomSheet sheet = new VaultDetailBottomSheet();
        sheet.entity = entity;
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetVaultDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (entity == null) {
            dismiss();
            return;
        }

        VerdictType verdict = VerdictType.fromString(entity.verdict);
        binding.tvDetailVerdict.setText(verdict.getDisplayLabel() + " (" + entity.score + "/100)");
        binding.tvDetailVerdict.setTextColor(ContextCompat.getColor(requireContext(), verdict.getColorRes()));
        binding.tvDetailVerdict.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), verdict.getBgColorRes()));

        binding.tvDetailClaim.setText(entity.claimText);
        binding.tvDetailSummary.setText(entity.summary);
        binding.etDetailTags.setText(entity.tagsCsv);
        binding.etDetailNotes.setText(entity.notes);

        bookmarked = entity.bookmarked;
        updateBookmarkButton();

        binding.btnDetailBookmark.setOnClickListener(v -> {
            bookmarked = !bookmarked;
            updateBookmarkButton();
        });

        binding.btnDetailSave.setOnClickListener(v -> {
            if (listener != null) {
                String notes = binding.etDetailNotes.getText() != null ? binding.etDetailNotes.getText().toString().trim() : "";
                String tags = binding.etDetailTags.getText() != null ? binding.etDetailTags.getText().toString().trim() : "";
                listener.onSaveEdits(entity, notes, tags, bookmarked);
            }
            dismiss();
        });

        binding.btnDetailReverify.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReverifyRequested(entity.claimText);
            }
            dismiss();
        });
    }

    private void updateBookmarkButton() {
        binding.btnDetailBookmark.setText(bookmarked ? "Bookmarked" : "Bookmark");
        binding.btnDetailBookmark.setIconResource(bookmarked ? R.drawable.ic_bookmark : R.drawable.ic_bookmark_outline);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
