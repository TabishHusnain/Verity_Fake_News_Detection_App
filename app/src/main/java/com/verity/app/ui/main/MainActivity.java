package com.verity.app.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.verity.app.R;
import com.verity.app.databinding.ActivityMainBinding;
import com.verity.app.service.NetworkMonitor;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_INCOMING_CLAIM = "extra_incoming_claim";

    private ActivityMainBinding binding;
    private NetworkMonitor networkMonitor;
    private SharedNavigationViewModel sharedViewModel;
    private NavController navController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sharedViewModel = new ViewModelProvider(this).get(SharedNavigationViewModel.class);

        setupInsets();
        setupNavigation();
        setupNetworkBanner();
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootMain, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, sys.top, sys.right, 0);
            android.view.ViewGroup.MarginLayoutParams lp =
                    (android.view.ViewGroup.MarginLayoutParams) binding.floatingNavCard.getLayoutParams();
            int baseMargin = Math.round(8 * getResources().getDisplayMetrics().density);
            lp.bottomMargin = baseMargin + sys.bottom;
            binding.floatingNavCard.setLayoutParams(lp);
            return insets;
        });
    }

    private void setupNavigation() {
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        if (navHost != null) {
            navController = navHost.getNavController();
            NavigationUI.setupWithNavController(binding.bottomNavigationView, navController);
            binding.bottomNavigationView.setOnItemSelectedListener(item -> {
                if (navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() == item.getItemId()) {
                    return true;
                }
                NavOptions options = new NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setEnterAnim(R.anim.verity_nav_enter)
                        .setExitAnim(R.anim.verity_nav_exit)
                        .setPopUpTo(R.id.scannerFragment, false)
                        .build();
                try {
                    navController.navigate(item.getItemId(), null, options);
                    return true;
                } catch (Exception e) {
                    return false;
                }
            });
        }
    }

    public void navigateToScanner() {
        if (navController != null) {
            binding.bottomNavigationView.setSelectedItemId(R.id.scannerFragment);
        }
    }

    private void setupNetworkBanner() {
        networkMonitor = new NetworkMonitor(this);
        networkMonitor.observeOnline().observe(this, online -> {
            boolean isOffline = (online != null && !online);
            binding.tvOfflineBanner.setVisibility(isOffline ? View.VISIBLE : View.GONE);
        });
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String extraClaim = intent.getStringExtra(EXTRA_INCOMING_CLAIM);
        if (extraClaim != null && !extraClaim.trim().isEmpty()) {
            sharedViewModel.postClaimToScan(extraClaim);
            navigateToScanner();
            return;
        }

        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String type = intent.getType();
            if ("text/plain".equals(type)) {
                String sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
                if (sharedText != null && !sharedText.trim().isEmpty()) {
                    sharedViewModel.postClaimToScan(sharedText);
                    navigateToScanner();
                }
            } else if (type != null && type.startsWith("image/")) {
                Uri imageUri = getParcelableExtraCompat(intent, Intent.EXTRA_STREAM, Uri.class);
                if (imageUri != null) {
                    sharedViewModel.postImageUriToScan(imageUri);
                    navigateToScanner();
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private <T> T getParcelableExtraCompat(Intent intent, String key, Class<T> clazz) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return intent.getParcelableExtra(key, clazz);
        }
        Object obj = intent.getParcelableExtra(key);
        return clazz.isInstance(obj) ? clazz.cast(obj) : null;
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (networkMonitor != null) networkMonitor.start();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (networkMonitor != null) networkMonitor.stop();
    }
}
