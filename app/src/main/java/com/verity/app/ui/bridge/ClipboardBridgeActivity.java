package com.verity.app.ui.bridge;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.verity.app.service.ChatGuardianService;
import com.verity.app.ui.main.MainActivity;
import com.verity.app.util.ClipboardHelper;

/**
 * 1ms invisible translucent activity that takes brief focus on Android 10-16+ so
 * ClipboardManager.getPrimaryClip() is readable legally, then delivers the text and finishes.
 */
public class ClipboardBridgeActivity extends AppCompatActivity {

    public static final String EXTRA_TARGET_MODE = "extra_target_mode";
    public static final String MODE_OVERLAY_GUARDIAN = "mode_overlay_guardian";
    public static final String MODE_OPEN_MAIN = "mode_open_main";

    private boolean handled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !handled) {
            handled = true;
            String clipText = ClipboardHelper.readPrimaryClipboardText(this);
            String mode = getIntent().getStringExtra(EXTRA_TARGET_MODE);

            if (MODE_OVERLAY_GUARDIAN.equals(mode)) {
                Intent broadcast = new Intent(ChatGuardianService.ACTION_CLIPBOARD_CAPTURED);
                broadcast.setPackage(getPackageName());
                broadcast.putExtra(ChatGuardianService.EXTRA_CLIPBOARD_TEXT, clipText);
                sendBroadcast(broadcast);
            } else {
                Intent main = new Intent(this, MainActivity.class);
                main.putExtra(MainActivity.EXTRA_INCOMING_CLAIM, clipText);
                main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(main);
            }
            finish();
            disableExitTransition();
        }
    }

    @SuppressWarnings("deprecation")
    private void disableExitTransition() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        } else {
            overridePendingTransition(0, 0);
        }
    }
}
