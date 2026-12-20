package com.verity.app.ui.vault;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.verity.app.R;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.databinding.ItemVaultEntryBinding;
import com.verity.app.domain.model.SyncState;
import com.verity.app.domain.model.VerdictType;
import java.util.ArrayList;
import java.util.List;

public class VaultAdapter extends RecyclerView.Adapter<VaultAdapter.VaultHolder> {

    public interface OnVaultItemListener {
        void onItemClicked(VerificationVaultEntity item);
        void onBookmarkToggled(VerificationVaultEntity item);
    }

    private final List<VerificationVaultEntity> items = new ArrayList<>();
    private final OnVaultItemListener listener;

    public VaultAdapter(OnVaultItemListener listener) {
        this.listener = listener;
    }

    public void submitList(List<VerificationVaultEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public VerificationVaultEntity getItemAt(int position) {
        return items.get(position);
    }

    @NonNull
    @Override
    public VaultHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemVaultEntryBinding binding = ItemVaultEntryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VaultHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VaultHolder holder, int position) {
        VerificationVaultEntity entity = items.get(position);
        Context ctx = holder.binding.getRoot().getContext();

        VerdictType verdict = VerdictType.fromString(entity.verdict);
        holder.binding.tvVaultVerdict.setText(verdict.getDisplayLabel());
        holder.binding.tvVaultVerdict.setTextColor(ContextCompat.getColor(ctx, verdict.getColorRes()));
        holder.binding.tvVaultVerdict.setBackgroundTintList(ContextCompat.getColorStateList(ctx, verdict.getBgColorRes()));

        holder.binding.tvVaultScore.setText(entity.score + "/100");
        SyncState syncState = SyncState.fromString(entity.syncState);
        if (!FirestoreVaultRepository.isFirebaseSignedIn(ctx)) {
            holder.binding.tvVaultSyncChip.setText("Saved Locally");
        } else {
            holder.binding.tvVaultSyncChip.setText(syncState == SyncState.SYNCED ? "Cloud Synced" : "Pending Sync");
        }

        holder.binding.ivVaultBookmark.setImageResource(
                entity.bookmarked ? R.drawable.ic_bookmark : R.drawable.ic_bookmark_outline);
        holder.binding.ivVaultBookmark.setOnClickListener(v -> listener.onBookmarkToggled(entity));

        holder.binding.tvVaultClaim.setText(entity.claimText);
        holder.binding.tvVaultSummary.setText(entity.summary);

        StringBuilder meta = new StringBuilder();
        if (entity.tagsCsv != null && !entity.tagsCsv.trim().isEmpty()) {
            meta.append("Tags: ").append(entity.tagsCsv.trim());
        }
        if (entity.notes != null && !entity.notes.trim().isEmpty()) {
            if (meta.length() > 0) meta.append(" • ");
            meta.append("Note: ").append(entity.notes.trim());
        }
        if (meta.length() > 0) {
            holder.binding.tvVaultTagsNotes.setVisibility(View.VISIBLE);
            holder.binding.tvVaultTagsNotes.setText(meta.toString());
        } else {
            holder.binding.tvVaultTagsNotes.setVisibility(View.GONE);
        }

        holder.binding.getRoot().setOnClickListener(v -> listener.onItemClicked(entity));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VaultHolder extends RecyclerView.ViewHolder {
        final ItemVaultEntryBinding binding;

        VaultHolder(ItemVaultEntryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
