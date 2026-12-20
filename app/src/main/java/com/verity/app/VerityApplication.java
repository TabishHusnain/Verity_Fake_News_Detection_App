package com.verity.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.color.DynamicColors;
import com.google.firebase.FirebaseApp;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.ui.recovery.CrashRecoveryActivity;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.atomic.AtomicBoolean;

public class VerityApplication extends Application {

    public static final String CHANNEL_GUARDIAN = "verity_guardian_channel";
    public static final String CHANNEL_SYNC = "verity_sync_channel";

    private static boolean firebaseAvailable = false;
    private final AtomicBoolean handlingCrash = new AtomicBoolean(false);

    public static boolean isFirebaseAvailable() {
        return firebaseAvailable;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        initTheme();
        DomainCredibilityRegistry.loadCustomRules(this);
        initFirebaseSafely();
        createNotificationChannels();
        installCrashRecoveryHandler();
    }

    private void initTheme() {
        AppPrefsManager prefs = new AppPrefsManager(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getNightMode());
        if (prefs.isDynamicColorEnabled()) {
            DynamicColors.applyToActivitiesIfAvailable(this);
        }
    }

    private void initFirebaseSafely() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp initialized = FirebaseApp.initializeApp(this);
                firebaseAvailable = (initialized != null);
            } else {
                firebaseAvailable = true;
            }
        } catch (Throwable t) {
            firebaseAvailable = false;
            Log.i("VerityApp", "Firebase not configured; running in Graceful Offline/Guest Mode.");
        }
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return;

            NotificationChannel guardian = new NotificationChannel(
                    CHANNEL_GUARDIAN,
                    getString(R.string.guardian_channel_name),
                    NotificationManager.IMPORTANCE_LOW
            );
            guardian.setDescription(getString(R.string.guardian_channel_desc));
            nm.createNotificationChannel(guardian);

            NotificationChannel sync = new NotificationChannel(
                    CHANNEL_SYNC,
                    getString(R.string.sync_channel_name),
                    NotificationManager.IMPORTANCE_MIN
            );
            sync.setDescription(getString(R.string.sync_channel_desc));
            nm.createNotificationChannel(sync);
        }
    }

    private void installCrashRecoveryHandler() {
        Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            if (handlingCrash.compareAndSet(false, true)) {
                try {
                    StringWriter sw = new StringWriter();
                    throwable.printStackTrace(new PrintWriter(sw));
                    String trace = sw.toString();
                    if (trace.length() > 1200) {
                        trace = trace.substring(0, 1200) + "...";
                    }

                    Intent intent = new Intent(this, CrashRecoveryActivity.class);
                    intent.putExtra(CrashRecoveryActivity.EXTRA_ERROR_SUMMARY,
                            throwable.getClass().getSimpleName() + ": " + String.valueOf(throwable.getMessage()));
                    intent.putExtra(CrashRecoveryActivity.EXTRA_STACK_TRACE, trace);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);

                    android.os.Process.killProcess(android.os.Process.myPid());
                    System.exit(1);
                    return;
                } catch (Throwable ignored) {
                }
            }
            if (defaultHandler != null) {
                defaultHandler.uncaughtException(thread, throwable);
            }
        });
    }
}
