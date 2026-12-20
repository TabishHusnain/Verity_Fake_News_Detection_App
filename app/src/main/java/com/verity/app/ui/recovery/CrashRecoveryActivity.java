package com.verity.app.ui.recovery;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.verity.app.databinding.ActivityCrashRecoveryBinding;
import com.verity.app.ui.splash.SplashActivity;

public class CrashRecoveryActivity extends AppCompatActivity {

    public static final String EXTRA_ERROR_SUMMARY = "extra_error_summary";
    public static final String EXTRA_STACK_TRACE = "extra_stack_trace";

    private ActivityCrashRecoveryBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityCrashRecoveryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootCrashRecovery, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int pad = Math.round(24 * getResources().getDisplayMetrics().density);
            v.setPadding(pad + sys.left, pad + sys.top, pad + sys.right, pad + sys.bottom);
            return insets;
        });

        String summary = getIntent().getStringExtra(EXTRA_ERROR_SUMMARY);
        String trace = getIntent().getStringExtra(EXTRA_STACK_TRACE);
        StringBuilder details = new StringBuilder();
        if (summary != null && !summary.isEmpty()) details.append(summary).append("\n\n");
        if (trace != null && !trace.isEmpty()) details.append(trace);
        binding.tvErrorDetails.setText(details.length() > 0 ? details.toString() : "Recovered from unexpected state.");

        binding.btnRestartSafe.setOnClickListener(v -> {
            Intent restart = new Intent(this, SplashActivity.class);
            restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(restart);
            finish();
        });
    }
}
