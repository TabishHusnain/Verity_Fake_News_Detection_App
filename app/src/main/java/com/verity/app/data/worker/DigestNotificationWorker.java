package com.verity.app.data.worker;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.verity.app.R;
import com.verity.app.VerityApplication;
import com.verity.app.data.local.RumorRadarEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.RumorRadarClient;
import com.verity.app.ui.main.MainActivity;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class DigestNotificationWorker extends Worker {

    private static final String PERIODIC_WORK_NAME = "verity_weekly_digest";
    private static final int DIGEST_NOTIFICATION_ID = 5051;

    public DigestNotificationWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void scheduleWeeklyDigest(Context context, boolean enabled) {
        WorkManager wm = WorkManager.getInstance(context.getApplicationContext());
        if (!enabled) {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME);
            return;
        }
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest req = new PeriodicWorkRequest.Builder(DigestNotificationWorker.class, 7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build();
        wm.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req);
    }

    public static void triggerPreviewNow(Context context) {
        OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(DigestNotificationWorker.class).build();
        WorkManager.getInstance(context.getApplicationContext()).enqueue(req);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context ctx = getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        VerityDatabase db = VerityDatabase.getInstance(ctx);
        List<RumorRadarEntity> items = db.rumorRadarDao().getAllSync();
        if (items.isEmpty()) {
            items = new RumorRadarClient().loadBundledFallback(ctx);
        }
        if (items.isEmpty()) return Result.success();

        RumorRadarEntity top = items.get(0);
        Intent open = new Intent(ctx, MainActivity.class);
        open.putExtra(MainActivity.EXTRA_INCOMING_CLAIM, top.title);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                ctx, 505, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new NotificationCompat.Builder(ctx, VerityApplication.CHANNEL_SYNC)
                .setSmallIcon(R.drawable.ic_verity_shield)
                .setContentTitle("Verity Fact-Check Digest")
                .setContentText(top.title)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(top.title + "\n" + top.summary))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();

        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.notify(DIGEST_NOTIFICATION_ID, notif);
        }
        return Result.success();
    }
}
