package com.verity.app.service;

import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;
import com.verity.app.R;
import com.verity.app.VerityApplication;
import com.verity.app.data.ai.VerificationCoordinator;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;
import com.verity.app.ui.bridge.ClipboardBridgeActivity;
import com.verity.app.ui.main.MainActivity;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatGuardianService extends Service {

    public static final String ACTION_CLIPBOARD_CAPTURED = "com.verity.app.ACTION_GUARDIAN_CLIPBOARD";
    public static final String ACTION_STOP_GUARDIAN = "com.verity.app.ACTION_STOP_GUARDIAN";
    public static final String EXTRA_CLIPBOARD_TEXT = "extra_clipboard_text";

    private static final int NOTIFICATION_ID = 4041;

    private WindowManager windowManager;
    private View bubbleView;
    private WindowManager.LayoutParams bubbleParams;
    private View miniCardView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final BroadcastReceiver clipboardReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ACTION_CLIPBOARD_CAPTURED.equals(intent.getAction())) {
                String text = intent.getStringExtra(EXTRA_CLIPBOARD_TEXT);
                showFloatingMiniCard(text != null ? text : "");
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        startGuardianForeground();

        IntentFilter filter = new IntentFilter(ACTION_CLIPBOARD_CAPTURED);
        ContextCompat.registerReceiver(this, clipboardReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);

        if (Settings.canDrawOverlays(this)) {
            attachFloatingBubble();
        } else {
            stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP_GUARDIAN.equals(intent.getAction())) {
            new AppPrefsManager(this).setChatGuardianActive(false);
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    private void startGuardianForeground() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent contentPi = PendingIntent.getActivity(
                this, 1, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, ChatGuardianService.class);
        stopIntent.setAction(ACTION_STOP_GUARDIAN);
        PendingIntent stopPi = PendingIntent.getService(
                this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, VerityApplication.CHANNEL_GUARDIAN)
                .setSmallIcon(R.drawable.ic_verity_shield)
                .setContentTitle(getString(R.string.guardian_notification_title))
                .setContentText(getString(R.string.guardian_notification_text))
                .setContentIntent(contentPi)
                .addAction(0, "Stop Guardian", stopPi)
                .setOngoing(true)
                .build();

        ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        );
    }

    private void attachFloatingBubble() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        Context themedContext = new ContextThemeWrapper(this, R.style.Theme_Verity);
        bubbleView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_chat_guardian_bubble, null);

        bubbleParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 24;
        bubbleParams.y = 320;

        setupBubbleDragAndClick();
        windowManager.addView(bubbleView, bubbleParams);
    }

    private void setupBubbleDragAndClick() {
        final int screenWidth = getResources().getDisplayMetrics().widthPixels;
        bubbleView.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = Math.round(event.getRawX() - initialTouchX);
                        int dy = Math.round(event.getRawY() - initialTouchY);
                        if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true;
                        bubbleParams.x = initialX + dx;
                        bubbleParams.y = initialY + dy;
                        if (windowManager != null && bubbleView.isAttachedToWindow()) {
                            windowManager.updateViewLayout(bubbleView, bubbleParams);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            launchClipboardBridge();
                        } else {
                            snapToEdge(screenWidth);
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void snapToEdge(int screenWidth) {
        int targetX = (bubbleParams.x + bubbleView.getWidth() / 2 < screenWidth / 2)
                ? 16
                : Math.max(16, screenWidth - bubbleView.getWidth() - 16);
        ValueAnimator animator = ValueAnimator.ofInt(bubbleParams.x, targetX);
        animator.setDuration(260);
        animator.setInterpolator(new OvershootInterpolator(1.2f));
        animator.addUpdateListener(a -> {
            bubbleParams.x = (int) a.getAnimatedValue();
            if (windowManager != null && bubbleView != null && bubbleView.isAttachedToWindow()) {
                windowManager.updateViewLayout(bubbleView, bubbleParams);
            }
        });
        animator.start();
    }

    private void launchClipboardBridge() {
        Intent bridge = new Intent(this, ClipboardBridgeActivity.class);
        bridge.putExtra(ClipboardBridgeActivity.EXTRA_TARGET_MODE, ClipboardBridgeActivity.MODE_OVERLAY_GUARDIAN);
        bridge.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(bridge);
    }

    private void showFloatingMiniCard(String claimText) {
        removeMiniCard();
        if (windowManager == null) return;

        Context themedContext = new ContextThemeWrapper(this, R.style.Theme_Verity);
        miniCardView = LayoutInflater.from(themedContext).inflate(R.layout.overlay_chat_guardian_card, null);

        WindowManager.LayoutParams cardParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );
        cardParams.gravity = Gravity.CENTER;

        TextView tvClaim = miniCardView.findViewById(R.id.tvMiniClaim);
        TextView tvVerdict = miniCardView.findViewById(R.id.tvMiniVerdict);
        TextView tvSummary = miniCardView.findViewById(R.id.tvMiniSummary);
        TextView btnClose = miniCardView.findViewById(R.id.btnCloseMiniCard);
        Button btnOpenFull = miniCardView.findViewById(R.id.btnOpenFullVerity);

        btnClose.setOnClickListener(v -> removeMiniCard());

        if (claimText.trim().isEmpty()) {
            tvClaim.setText("Clipboard is empty. Copy a message or link in your chat app first.");
            tvVerdict.setText("No Clipboard Text");
            tvSummary.setText("Highlight & copy any suspicious forward, then tap the Verity bubble.");
            btnOpenFull.setOnClickListener(v -> removeMiniCard());
            windowManager.addView(miniCardView, cardParams);
            return;
        }

        tvClaim.setText(claimText);
        tvVerdict.setText("Running Adversarial Check...");
        tvSummary.setText("Evaluating sources and manipulation signals...");

        btnOpenFull.setOnClickListener(v -> {
            removeMiniCard();
            Intent main = new Intent(this, MainActivity.class);
            main.putExtra(MainActivity.EXTRA_INCOMING_CLAIM, claimText);
            main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(main);
        });

        windowManager.addView(miniCardView, cardParams);

        executor.execute(() -> {
            try {
                VerificationCoordinator coordinator = new VerificationCoordinator();
                VerificationResult res = coordinator.executeVerification(
                        this, new VerificationRequest(claimText, VerificationLens.GENERAL));
                mainHandler.post(() -> {
                    if (miniCardView == null) return;
                    tvVerdict.setText(res.getVerdict().getDisplayLabel() + " (" + res.getScore() + "/100)");
                    tvVerdict.setTextColor(ContextCompat.getColor(this, res.getVerdict().getColorRes()));
                    tvSummary.setText(res.getSummary());
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (miniCardView == null) return;
                    tvVerdict.setText("Check Paused");
                    tvSummary.setText(e.getMessage() != null ? e.getMessage() : "Unable to verify right now.");
                });
            }
        });
    }

    private void removeMiniCard() {
        if (windowManager != null && miniCardView != null && miniCardView.isAttachedToWindow()) {
            windowManager.removeView(miniCardView);
            miniCardView = null;
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(clipboardReceiver);
        } catch (Exception ignored) {
        }
        removeMiniCard();
        if (windowManager != null && bubbleView != null && bubbleView.isAttachedToWindow()) {
            windowManager.removeView(bubbleView);
        }
        executor.shutdownNow();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
