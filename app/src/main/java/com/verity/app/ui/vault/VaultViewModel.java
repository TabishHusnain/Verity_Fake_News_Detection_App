package com.verity.app.ui.vault;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.verity.app.data.local.VerificationVaultDao;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.worker.VaultSyncWorker;
import com.verity.app.domain.model.SyncState;
import com.verity.app.domain.model.VerdictType;
import com.verity.app.util.HashUtils;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VaultViewModel extends AndroidViewModel {

    private final VerificationVaultDao dao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public VaultViewModel(@NonNull Application application) {
        super(application);
        this.dao = VerityDatabase.getInstance(application).verificationVaultDao();
    }

    public LiveData<List<VerificationVaultEntity>> observeVault() {
        return dao.observeVisibleVault();
    }

    public void addManualClaim(String claimText, String notes, String tags) {
        executor.execute(() -> {
            VerificationVaultEntity entity = new VerificationVaultEntity();
            entity.id = UUID.randomUUID().toString();
            entity.claimHash = HashUtils.claimCacheKey(claimText, "GENERAL");
            entity.claimText = claimText;
            entity.verdict = VerdictType.INSUFFICIENT_EVIDENCE.name();
            entity.score = 50;
            entity.evidenceConfidence = 0;
            entity.summary = "Logged manually for follow-up verification.";
            entity.lensName = "GENERAL";
            entity.engineLabel = "Manual Vault Entry";
            entity.notes = notes != null ? notes : "";
            entity.tagsCsv = tags != null ? tags : "Manual";
            entity.bookmarked = false;
            entity.syncState = SyncState.PENDING_UPLOAD.name();
            long now = System.currentTimeMillis();
            entity.createdAtMillis = now;
            entity.updatedAtMillis = now;
            dao.insertOrReplace(entity);
            VaultSyncWorker.enqueueSync(getApplication());
        });
    }

    public void updateNotesAndTags(VerificationVaultEntity entity, String notes, String tags, boolean bookmarked) {
        executor.execute(() -> {
            entity.notes = notes;
            entity.tagsCsv = tags;
            entity.bookmarked = bookmarked;
            entity.updatedAtMillis = System.currentTimeMillis();
            entity.syncState = SyncState.PENDING_UPLOAD.name();
            dao.update(entity);
            VaultSyncWorker.enqueueSync(getApplication());
        });
    }

    public void toggleBookmark(VerificationVaultEntity entity) {
        updateNotesAndTags(entity, entity.notes, entity.tagsCsv, !entity.bookmarked);
    }

    public void markPendingDelete(VerificationVaultEntity entity) {
        executor.execute(() -> {
            entity.syncState = SyncState.PENDING_DELETE.name();
            entity.updatedAtMillis = System.currentTimeMillis();
            dao.update(entity);
            VaultSyncWorker.enqueueSync(getApplication());
        });
    }

    public void restoreDeleted(VerificationVaultEntity entity) {
        executor.execute(() -> {
            entity.syncState = SyncState.PENDING_UPLOAD.name();
            entity.updatedAtMillis = System.currentTimeMillis();
            dao.insertOrReplace(entity);
            VaultSyncWorker.enqueueSync(getApplication());
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
