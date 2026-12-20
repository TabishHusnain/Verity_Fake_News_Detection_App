package com.verity.app.data.local;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import androidx.work.WorkManager;
import com.verity.app.service.ChatGuardianService;
import com.verity.app.widget.VerityWidgetProvider;
import java.util.concurrent.Executors;

/**
 * Ensures strict per-account privacy isolation across Room SQLite, SharedPreferences,
 * WorkManager sync jobs, and Home Screen Widgets.
 */
public final class UserSessionManager {

    public static final String GUEST_OWNER_UID = "__GUEST__";
    private static final String SYNC_WORK_NAME = "verity_vault_sync";

    private UserSessionManager() {}

    public static void switchToAccountAndRun(Context context, String newOwnerUid, Runnable onMainReady) {
        Context appCtx = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            AppPrefsManager prefs = new AppPrefsManager(appCtx);
            String previousUid = prefs.getLastOwnerUid();
            String targetUid = (newOwnerUid != null && !newOwnerUid.isEmpty()) ? newOwnerUid : GUEST_OWNER_UID;

            if (!previousUid.equals(targetUid)) {
                WorkManager.getInstance(appCtx).cancelUniqueWork(SYNC_WORK_NAME);
                wipeUserLocalTables(appCtx);
                prefs.setBiometricLockEnabled(false);
                prefs.setChatGuardianActive(false);
                // Reset scan counter for the new account
                prefs.resetUserSessionFlags();
                prefs.setGuestMode(GUEST_OWNER_UID.equals(targetUid));
            }
            prefs.setLastOwnerUid(targetUid);
            VerityWidgetProvider.refreshAllWidgets(appCtx);
            if (onMainReady != null) {
                main.post(onMainReady);
            }
        });
    }

    public static void clearSessionOnSignOut(Context context, Runnable onMainDone) {
        Context appCtx = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        appCtx.stopService(new Intent(appCtx, ChatGuardianService.class));

        Executors.newSingleThreadExecutor().execute(() -> {
            WorkManager.getInstance(appCtx).cancelUniqueWork(SYNC_WORK_NAME);
            wipeUserLocalTables(appCtx);
            new AppPrefsManager(appCtx).resetUserSessionFlags();
            VerityWidgetProvider.refreshAllWidgets(appCtx);
            if (onMainDone != null) {
                main.post(onMainDone);
            }
        });
    }

    public static void wipeUserLocalTables(Context context) {
        VerityDatabase db = VerityDatabase.getInstance(context.getApplicationContext());
        db.verificationVaultDao().clearAll();
        db.cachedVerificationDao().clearAll();
        db.preBunkStatsDao().clearAll();
    }
}
