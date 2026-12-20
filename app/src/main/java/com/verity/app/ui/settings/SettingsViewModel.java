package com.verity.app.ui.settings;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.verity.app.VerityApplication;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.PreBunkStatsEntity;
import com.verity.app.data.local.SecurePrefsManager;
import com.verity.app.data.local.UserSessionManager;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.FirestoreVaultRepository;
import java.io.File;
import java.io.FileWriter;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsViewModel extends AndroidViewModel {

    private final VerityDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<File> exportedBackupFile = new MutableLiveData<>();
    private final MutableLiveData<Boolean> accountDeleted = new MutableLiveData<>(false);

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        this.db = VerityDatabase.getInstance(application);
    }

    public LiveData<List<VerificationVaultEntity>> observeVaultEntries() {
        return db.verificationVaultDao().observeVisibleVault();
    }

    public LiveData<PreBunkStatsEntity> observePreBunkStats() {
        return db.preBunkStatsDao().observeStats();
    }

    public LiveData<File> observeExportedFile() { return exportedBackupFile; }
    public LiveData<Boolean> observeAccountDeleted() { return accountDeleted; }

    public int[] computeLast7DaysHistogram(List<VerificationVaultEntity> entries) {
        int[] counts = new int[7];
        if (entries == null) return counts;
        long now = System.currentTimeMillis();
        long dayMs = 24L * 60L * 60L * 1000L;
        for (VerificationVaultEntity e : entries) {
            long ageDays = (now - e.createdAtMillis) / dayMs;
            if (ageDays >= 0 && ageDays < 7) {
                int idx = 6 - (int) ageDays;
                counts[idx]++;
            }
        }
        return counts;
    }

    public void exportVaultBackupJson() {
        executor.execute(() -> {
            try {
                List<VerificationVaultEntity> all = db.verificationVaultDao().getAllVisibleSync();
                File dir = new File(getApplication().getCacheDir(), "exports");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, "verity_vault_backup.json");
                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                try (FileWriter fw = new FileWriter(out)) {
                    fw.write(gson.toJson(all));
                }
                exportedBackupFile.postValue(out);
            } catch (Exception ignored) {
            }
        });
    }

    public void deleteAccountAndAllData() {
        executor.execute(() -> {
            if (FirestoreVaultRepository.isFirebaseSignedIn(getApplication())) {
                new FirestoreVaultRepository().deleteAllUserCloudDataSync(getApplication());
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null) {
                    try {
                        com.google.android.gms.tasks.Tasks.await(user.delete());
                    } catch (Exception ignored) {
                    }
                }
                if (VerityApplication.isFirebaseAvailable()) {
                    FirebaseAuth.getInstance().signOut();
                }
            }
            UserSessionManager.wipeUserLocalTables(getApplication());
            new SecurePrefsManager(getApplication()).clearAllKeys();
            new AppPrefsManager(getApplication()).resetUserSessionFlags();
            accountDeleted.postValue(true);
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
