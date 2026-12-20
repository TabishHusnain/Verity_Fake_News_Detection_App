package com.verity.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import com.verity.app.R;
import com.verity.app.data.local.PreBunkStatsEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.ui.bridge.ClipboardBridgeActivity;
import java.util.concurrent.Executors;

public class VerityWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds);
    }

    public static void refreshAllWidgets(Context context) {
        Context appCtx = context.getApplicationContext();
        AppWidgetManager mgr = AppWidgetManager.getInstance(appCtx);
        ComponentName cn = new ComponentName(appCtx, VerityWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        if (ids != null && ids.length > 0) {
            updateWidgetsAsync(appCtx, mgr, ids);
        }
    }

    private static void updateWidgetsAsync(Context context, AppWidgetManager mgr, int[] ids) {
        Executors.newSingleThreadExecutor().execute(() -> {
            int vaultCount = 0;
            int streak = 0;
            try {
                VerityDatabase db = VerityDatabase.getInstance(context);
                vaultCount = db.verificationVaultDao().getVisibleCountSync();
                PreBunkStatsEntity stats = db.preBunkStatsDao().getStatsSync();
                if (stats != null) streak = stats.dailyStreak;
            } catch (Exception ignored) {
            }

            Intent scanIntent = new Intent(context, ClipboardBridgeActivity.class);
            scanIntent.putExtra(ClipboardBridgeActivity.EXTRA_TARGET_MODE, ClipboardBridgeActivity.MODE_OPEN_MAIN);
            scanIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            PendingIntent pi = PendingIntent.getActivity(
                    context, 3031, scanIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            for (int widgetId : ids) {
                RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_verity_quick_scan);
                views.setTextViewText(R.id.tvWidgetStats, "Vault: " + vaultCount + " • Pre-Bunk Streak: " + streak + "d");
                views.setOnClickPendingIntent(R.id.btnWidgetScanClipboard, pi);
                mgr.updateAppWidget(widgetId, views);
            }
        });
    }
}
