package com.verity.app.data.worker;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.VerificationVaultDao;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.domain.model.SyncState;
import com.verity.app.widget.VerityWidgetProvider;
import java.util.List;

public class VaultSyncWorker extends Worker {

    private static final String UNIQUE_WORK_NAME = "verity_vault_sync";

    public VaultSyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void enqueueSync(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(VaultSyncWorker.class)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        VerityDatabase db = VerityDatabase.getInstance(context);
        VerityWidgetProvider.refreshAllWidgets(context);

        if (!FirestoreVaultRepository.isFirebaseSignedIn(context)) {
            return Result.success();
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String expectedUid = new AppPrefsManager(context).getLastOwnerUid();
        if (currentUser == null || (!expectedUid.isEmpty() && !expectedUid.equals(currentUser.getUid()))) {
            // Session mismatch guard: never sync one user's local rows into another user's cloud account.
            return Result.success();
        }

        VerificationVaultDao dao = db.verificationVaultDao();
        FirestoreVaultRepository repo = new FirestoreVaultRepository();
        List<VerificationVaultEntity> pending = dao.getPendingSync();
        boolean allOk = true;

        // 1. Push local pending uploads and deletes
        for (VerificationVaultEntity entity : pending) {
            SyncState state = SyncState.fromString(entity.syncState);
            if (state == SyncState.PENDING_UPLOAD) {
                boolean uploaded = repo.uploadVaultEntrySync(context, entity);
                if (uploaded) {
                    entity.syncState = SyncState.SYNCED.name();
                    dao.update(entity);
                } else {
                    allOk = false;
                }
            } else if (state == SyncState.PENDING_DELETE) {
                boolean deleted = repo.deleteVaultEntrySync(context, entity.id);
                if (deleted) {
                    dao.deleteById(entity.id);
                } else {
                    allOk = false;
                }
            }
        }

        // 2. Pull any remote records from Firestore into Room
        boolean pulled = repo.pullUserVaultFromFirestoreSync(context, dao);
        if (!pulled) allOk = false;

        // 3. Two-way merge Pre-Bunk stats
        repo.syncPreBunkStatsSync(context, db.preBunkStatsDao());
        VerityWidgetProvider.refreshAllWidgets(context);

        return allOk ? Result.success() : Result.retry();
    }
}
