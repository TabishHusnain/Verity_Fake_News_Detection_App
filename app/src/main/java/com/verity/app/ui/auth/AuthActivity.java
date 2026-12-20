package com.verity.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.verity.app.R;
import com.verity.app.VerityApplication;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.UserSessionManager;
import com.verity.app.data.worker.VaultSyncWorker;
import com.verity.app.databinding.ActivityAuthBinding;
import com.verity.app.ui.main.MainActivity;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;
    private boolean isCreateAccount = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootAuth, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return insets;
        });

        setupTabs();
        setupValidationWatchers();
        setupActions();
    }

    private void setupTabs() {
        binding.tabLayoutAuth.addTab(binding.tabLayoutAuth.newTab().setText("Sign In"));
        binding.tabLayoutAuth.addTab(binding.tabLayoutAuth.newTab().setText("Create Account"));
        binding.tabLayoutAuth.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isCreateAccount = (tab.getPosition() == 1);
                binding.tilDisplayName.setVisibility(isCreateAccount ? View.VISIBLE : View.GONE);
                binding.passwordStrengthContainer.setVisibility(isCreateAccount ? View.VISIBLE : View.GONE);
                binding.btnForgotPassword.setVisibility(isCreateAccount ? View.GONE : View.VISIBLE);
                binding.btnAuthSubmit.setText(isCreateAccount ? "Create Account" : "Sign In");
                binding.tilEmail.setError(null);
                binding.tilPassword.setError(null);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupValidationWatchers() {
        binding.etEmail.addTextChangedListener(new SimpleWatcher(() -> {
            String email = textOf(binding.etEmail);
            if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.setError("Enter a valid email address");
            } else {
                binding.tilEmail.setError(null);
            }
        }));

        binding.etPassword.addTextChangedListener(new SimpleWatcher(() -> {
            String pwd = textOf(binding.etPassword);
            updatePasswordStrength(pwd);
            if (!pwd.isEmpty() && pwd.length() < 6) {
                binding.tilPassword.setError("Password must be at least 6 characters");
            } else {
                binding.tilPassword.setError(null);
            }
        }));
    }

    private void updatePasswordStrength(String pwd) {
        int score = 0;
        if (pwd.length() >= 6) score += 25;
        if (pwd.length() >= 10) score += 25;
        if (pwd.matches(".*[A-Z].*") && pwd.matches(".*[a-z].*")) score += 25;
        if (pwd.matches(".*[0-9].*") || pwd.matches(".*[^a-zA-Z0-9].*")) score += 25;

        binding.progressPasswordStrength.setProgress(score);
        String label;
        int colorRes;
        if (score >= 75) {
            label = "Password strength: Strong";
            colorRes = R.color.verdict_verified;
        } else if (score >= 50) {
            label = "Password strength: Fair";
            colorRes = R.color.verdict_misleading;
        } else {
            label = "Password strength: Weak";
            colorRes = R.color.verdict_false;
        }
        binding.tvPasswordStrength.setText(label);
        binding.progressPasswordStrength.setIndicatorColor(ContextCompat.getColor(this, colorRes));
    }

    private void setupActions() {
        binding.btnAuthSubmit.setOnClickListener(v -> submitAuth());
        binding.btnForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        binding.btnGuestMode.setOnClickListener(v -> enterGuestMode());
    }

    private void submitAuth() {
        String email = textOf(binding.etEmail);
        String password = textOf(binding.etPassword);
        String displayName = textOf(binding.etDisplayName);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Valid email required");
            return;
        }
        if (password.length() < 6) {
            binding.tilPassword.setError("At least 6 characters required");
            return;
        }
        if (!VerityApplication.isFirebaseAvailable()) {
            Snackbar.make(binding.rootAuth,
                    "Firebase google-services.json not configured yet. Use Guest Mode for full offline access.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        setLoading(true);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (isCreateAccount) {
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(res -> {
                        FirebaseUser user = res.getUser();
                        String chosenName = displayName.isEmpty() ? email.split("@")[0] : displayName;
                        if (user != null) {
                            user.updateProfile(new UserProfileChangeRequest.Builder()
                                    .setDisplayName(chosenName)
                                    .build());
                        }
                        String uid = user != null ? user.getUid() : "";
                        UserSessionManager.switchToAccountAndRun(this, uid, () -> {
                            AppPrefsManager prefs = new AppPrefsManager(this);
                            prefs.setGuestMode(false);
                            prefs.setDisplayName(chosenName);
                            VaultSyncWorker.enqueueSync(this);
                            setLoading(false);
                            openMain();
                        });
                    })
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Snackbar.make(binding.rootAuth,
                                e.getMessage() != null ? e.getMessage() : "Account creation failed.",
                                Snackbar.LENGTH_LONG).show();
                    });
        } else {
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(res -> {
                        FirebaseUser user = res.getUser();
                        String uid = user != null ? user.getUid() : "";
                        String name = (user != null && user.getDisplayName() != null) ? user.getDisplayName() : "";
                        UserSessionManager.switchToAccountAndRun(this, uid, () -> {
                            AppPrefsManager prefs = new AppPrefsManager(this);
                            prefs.setGuestMode(false);
                            if (!name.isEmpty()) {
                                prefs.setDisplayName(name);
                            }
                            VaultSyncWorker.enqueueSync(this);
                            setLoading(false);
                            openMain();
                        });
                    })
                    .addOnFailureListener(e -> {
                        setLoading(false);
                        Snackbar.make(binding.rootAuth,
                                e.getMessage() != null ? e.getMessage() : "Sign-in failed.",
                                Snackbar.LENGTH_LONG).show();
                    });
        }
    }

    private void showForgotPasswordDialog() {
        if (!VerityApplication.isFirebaseAvailable()) {
            Snackbar.make(binding.rootAuth,
                    "Firebase is not configured yet. Add google-services.json or continue as Guest.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        final EditText input = new EditText(this);
        input.setHint("Enter your registered email");
        input.setText(textOf(binding.etEmail));
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset Password")
                .setMessage("We'll send a Firebase password reset link to your email.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send Link", (dialog, which) -> {
                    String mail = input.getText() != null ? input.getText().toString().trim() : "";
                    if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) {
                        Snackbar.make(binding.rootAuth, "Enter a valid email address.", Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    FirebaseAuth.getInstance().sendPasswordResetEmail(mail)
                            .addOnSuccessListener(unused -> Snackbar.make(binding.rootAuth,
                                    "Reset link sent to " + mail, Snackbar.LENGTH_LONG).show())
                            .addOnFailureListener(e -> Snackbar.make(binding.rootAuth,
                                    e.getMessage() != null ? e.getMessage() : "Failed to send reset link.",
                                    Snackbar.LENGTH_LONG).show());
                })
                .show();
    }

    private void enterGuestMode() {
        UserSessionManager.switchToAccountAndRun(this, UserSessionManager.GUEST_OWNER_UID, () -> {
            AppPrefsManager prefs = new AppPrefsManager(this);
            prefs.setGuestMode(true);
            prefs.setDisplayName("Guest User");
            openMain();
        });
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLoading(boolean loading) {
        binding.progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnAuthSubmit.setEnabled(!loading);
    }

    private String textOf(EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private static class SimpleWatcher implements TextWatcher {
        private final Runnable callback;
        SimpleWatcher(Runnable callback) { this.callback = callback; }
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
        @Override public void afterTextChanged(Editable s) { callback.run(); }
    }
}
