package com.verity.app.ui.splash;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.databinding.ActivitySplashBinding;
import com.verity.app.ui.auth.AuthActivity;
import com.verity.app.ui.main.MainActivity;
import com.verity.app.ui.onboarding.OnboardingActivity;

public class SplashActivity extends AppCompatActivity {

    private ActivitySplashBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable routeRunnable = this::routeNextScreen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootSplash, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return insets;
        });

        binding.verityLogoView.playRevealAnimation();
        binding.tvSplashTitle.animate().alpha(1f).setStartDelay(300).setDuration(600).start();
        binding.tvSplashTagline.animate().alpha(1f).setStartDelay(550).setDuration(600).start();

        handler.postDelayed(routeRunnable, 1650);
    }

    private void routeNextScreen() {
        AppPrefsManager prefs = new AppPrefsManager(this);
        Intent next;
        if (!prefs.isOnboardingDone()) {
            next = new Intent(this, OnboardingActivity.class);
        } else if (prefs.isGuestMode() || FirestoreVaultRepository.isFirebaseSignedIn(this)) {
            next = new Intent(this, MainActivity.class);
        } else {
            next = new Intent(this, AuthActivity.class);
        }
        startActivity(next);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            applyLegacyFade();
        }
        finish();
    }

    @SuppressWarnings("deprecation")
    private void applyLegacyFade() {
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(routeRunnable);
    }
}
