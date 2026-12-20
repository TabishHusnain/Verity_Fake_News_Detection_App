package com.verity.app.ui.bridge;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.verity.app.ui.main.MainActivity;

/**
 * Handles android.intent.action.PROCESS_TEXT so highlighting text in any app
 * offers "Verify with Verity" in the selection menu.
 */
public class ProcessTextActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CharSequence selected = getIntent().getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        String claim = selected != null ? selected.toString().trim() : "";

        Intent main = new Intent(this, MainActivity.class);
        main.putExtra(MainActivity.EXTRA_INCOMING_CLAIM, claim);
        main.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(main);
        finish();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0);
        } else {
            disableLegacyTransition();
        }
    }

    @SuppressWarnings("deprecation")
    private void disableLegacyTransition() {
        overridePendingTransition(0, 0);
    }
}
