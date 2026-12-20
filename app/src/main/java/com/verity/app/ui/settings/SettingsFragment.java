package com.verity.app.ui.settings;

import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.verity.app.R;
import com.verity.app.VerityApplication;
import com.verity.app.data.ai.VerificationEngineFactory;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.SecurePrefsManager;
import com.verity.app.data.local.UserSessionManager;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.data.worker.DigestNotificationWorker;
import com.verity.app.databinding.FragmentSettingsBinding;
import com.verity.app.domain.model.VerdictType;
import com.verity.app.service.ChatGuardianService;
import com.verity.app.ui.admin.AdminConsoleBottomSheet;
import com.verity.app.ui.auth.AuthActivity;
import com.verity.app.ui.prebunk.PreBunkViewModel;
import java.io.File;
import java.util.List;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;
    private AppPrefsManager appPrefs;
    private SecurePrefsManager securePrefs;
    private boolean adminUnlocked = false;

    private final ActivityResultLauncher<Intent> overlayPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (binding == null) return;
                if (Settings.canDrawOverlays(requireContext())) {
                    startGuardianService();
                } else {
                    binding.switchChatGuardian.setChecked(false);
                    appPrefs.setChatGuardianActive(false);
                    Snackbar.make(binding.getRoot(), "Overlay permission declined.", Snackbar.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        appPrefs = new AppPrefsManager(requireContext());
        securePrefs = new SecurePrefsManager(requireContext());

        bindProfileHeader();
        bindInitialToggles();
        setupListeners();
        observeAnalytics();
    }

    private void bindProfileHeader() {
        binding.tvProfileName.setText(appPrefs.getDisplayName());
        if (FirestoreVaultRepository.isFirebaseSignedIn(requireContext())) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            binding.tvProfileMeta.setText(user != null && user.getEmail() != null
                    ? user.getEmail() + " • Cloud Sync Enabled"
                    : "Signed in • Cloud Sync Enabled");
        } else {
            binding.tvProfileMeta.setText("Guest / Offline Demo Mode (Local Room Storage)");
        }
        binding.tvStatScans.setText(appPrefs.getTotalScans() + "\nScans");
    }

    private void bindInitialToggles() {
        boolean cloudPresent = VerificationEngineFactory.isCloudImplementationPresent();
        boolean localPresent = VerificationEngineFactory.isLocalImplementationPresent();
        applyAdminLockUiState(cloudPresent, localPresent);

        String mode = appPrefs.getEngineMode();
        if (AppPrefsManager.ENGINE_CLOUD_GEMINI.equals(mode) && cloudPresent) {
            binding.toggleAiEngine.check(R.id.btnEngineCloud);
        } else if (localPresent) {
            binding.toggleAiEngine.check(R.id.btnEngineLocal);
        }

        binding.switchChatGuardian.setChecked(appPrefs.isChatGuardianActive() && Settings.canDrawOverlays(requireContext()));
        int nightFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        binding.switchDarkMode.setChecked(nightFlags == Configuration.UI_MODE_NIGHT_YES);
        binding.switchAutoSave.setChecked(appPrefs.isAutoSaveEnabled());
        binding.switchAutoTts.setChecked(appPrefs.isAutoTtsEnabled());
        binding.switchBiometricVault.setChecked(appPrefs.isBiometricLockEnabled());
        binding.switchDynamicColor.setChecked(appPrefs.isDynamicColorEnabled());
        binding.switchWeeklyDigest.setChecked(appPrefs.isWeeklyDigestEnabled());
    }

    private void setupListeners() {
        binding.toggleAiEngine.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            if (checkedId == R.id.btnEngineCloud) {
                appPrefs.setEngineMode(AppPrefsManager.ENGINE_CLOUD_GEMINI);
            } else if (checkedId == R.id.btnEngineLocal) {
                appPrefs.setEngineMode(AppPrefsManager.ENGINE_LOCAL_TFLITE);
            }
        });

        binding.btnConfigureApiKeys.setOnClickListener(v -> {
            if (!adminUnlocked) {
                promptAdminAccess(this::showApiKeysDialog);
            } else {
                showApiKeysDialog();
            }
        });

        binding.btnOpenAdminConsole.setOnClickListener(v -> {
            if (adminUnlocked) {
                openAdminConsoleSheet();
            } else {
                promptAdminAccess(this::openAdminConsoleSheet);
            }
        });

        binding.switchChatGuardian.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            if (checked) {
                if (Settings.canDrawOverlays(requireContext())) {
                    startGuardianService();
                } else {
                    Intent perm = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + requireContext().getPackageName()));
                    overlayPermissionLauncher.launch(perm);
                }
            } else {
                stopGuardianService();
            }
        });

        binding.switchDarkMode.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            int mode = checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
            appPrefs.setNightMode(mode);
            AppCompatDelegate.setDefaultNightMode(mode);
        });

        binding.switchAutoSave.setOnCheckedChangeListener((btn, checked) -> appPrefs.setAutoSaveEnabled(checked));
        binding.switchAutoTts.setOnCheckedChangeListener((btn, checked) -> appPrefs.setAutoTtsEnabled(checked));
        binding.switchBiometricVault.setOnCheckedChangeListener((btn, checked) -> appPrefs.setBiometricLockEnabled(checked));
        binding.switchDynamicColor.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            appPrefs.setDynamicColorEnabled(checked);
            Snackbar.make(binding.getRoot(), "Restart Verity to apply Material You wallpaper colors.", Snackbar.LENGTH_SHORT).show();
        });
        binding.switchWeeklyDigest.setOnCheckedChangeListener((btn, checked) -> {
            if (!btn.isPressed()) return;
            appPrefs.setWeeklyDigestEnabled(checked);
            DigestNotificationWorker.scheduleWeeklyDigest(requireContext(), checked);
        });
        binding.btnPreviewDigest.setOnClickListener(v -> {
            DigestNotificationWorker.triggerPreviewNow(requireContext());
            Snackbar.make(binding.getRoot(), "Digest notification queued.", Snackbar.LENGTH_SHORT).show();
        });

        binding.btnExportBackup.setOnClickListener(v -> viewModel.exportVaultBackupJson());
        binding.btnSignOut.setOnClickListener(v -> signOutUser());
        binding.btnDeleteAccount.setOnClickListener(v -> confirmDeleteAccount());
    }

    private void observeAnalytics() {
        viewModel.observeVaultEntries().observe(getViewLifecycleOwner(), entries -> {
            if (entries == null) return;
            binding.tvStatVault.setText(entries.size() + "\nVault Items");

            int verified = 0, misleading = 0, fabricated = 0, other = 0;
            for (VerificationVaultEntity e : entries) {
                VerdictType vt = VerdictType.fromString(e.verdict);
                if (vt == VerdictType.VERIFIED) verified++;
                else if (vt == VerdictType.MISLEADING) misleading++;
                else if (vt == VerdictType.FABRICATED) fabricated++;
                else other++;
            }
            binding.donutChartView.setCounts(verified, misleading, fabricated, other);
            binding.weeklyBarView.setDailyCounts(viewModel.computeLast7DaysHistogram(entries));
        });

        viewModel.observePreBunkStats().observe(getViewLifecycleOwner(), stats -> {
            int best = stats != null ? stats.highScore : 0;
            String rank = PreBunkViewModel.computeRank(best);
            binding.tvStatPreBunk.setText(best + "\n" + rank);
        });

        viewModel.observeExportedFile().observe(getViewLifecycleOwner(), this::shareBackupFile);
        viewModel.observeAccountDeleted().observe(getViewLifecycleOwner(), deleted -> {
            if (Boolean.TRUE.equals(deleted)) {
                routeToAuth();
            }
        });
    }

    private void startGuardianService() {
        appPrefs.setChatGuardianActive(true);
        Intent intent = new Intent(requireContext(), ChatGuardianService.class);
        ContextCompat.startForegroundService(requireContext(), intent);
        Snackbar.make(binding.getRoot(), "Chat Guardian bubble active.", Snackbar.LENGTH_SHORT).show();
    }

    private void stopGuardianService() {
        appPrefs.setChatGuardianActive(false);
        requireContext().stopService(new Intent(requireContext(), ChatGuardianService.class));
    }

    private void applyAdminLockUiState(boolean cloudPresent, boolean localPresent) {
        boolean engineLockedForUsers = securePrefs.isAdminEngineLocked() && !adminUnlocked;
        binding.btnEngineCloud.setEnabled(cloudPresent && !engineLockedForUsers);
        binding.btnEngineLocal.setEnabled(localPresent && !engineLockedForUsers);
        binding.btnConfigureApiKeys.setText(adminUnlocked
                ? "Configure Gemini & Fact-Check API Keys"
                : "Configure API Keys (Admin Locked)");
        binding.tvAdminLockStatus.setText(adminUnlocked ? "UNLOCKED" : "LOCKED");
        binding.tvAdminLockStatus.setTextColor(ContextCompat.getColor(
                requireContext(), adminUnlocked ? R.color.verdict_verified : R.color.verdict_misleading));
        binding.btnOpenAdminConsole.setText(adminUnlocked ? "Open Admin Console" : "Unlock Admin Console");
    }

    private void promptAdminAccess(Runnable onGranted) {
        boolean hasPin = securePrefs.hasAdminPin();
        EditText input = new EditText(requireContext());
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(hasPin ? "Enter Admin PIN" : "Create 4-6 digit Admin PIN");
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, 0);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(hasPin ? "Admin Authentication Required" : "Set Up Admin PIN")
                .setMessage(hasPin
                        ? "This control is restricted to Admin. Enter your Admin PIN to unlock."
                        : "Create an Admin PIN to protect API keys, domain overrides, and engine policies.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(hasPin ? "Unlock" : "Save PIN & Unlock", (d, w) -> {
                    String pin = input.getText() != null ? input.getText().toString().trim() : "";
                    if (!hasPin) {
                        if (pin.length() < 4) {
                            Snackbar.make(binding.getRoot(), "Admin PIN must be at least 4 digits.", Snackbar.LENGTH_SHORT).show();
                            return;
                        }
                        securePrefs.setAdminPin(pin);
                        adminUnlocked = true;
                    } else if (securePrefs.verifyAdminPin(pin)) {
                        adminUnlocked = true;
                    } else {
                        Snackbar.make(binding.getRoot(), "Incorrect Admin PIN.", Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    applyAdminLockUiState(
                            VerificationEngineFactory.isCloudImplementationPresent(),
                            VerificationEngineFactory.isLocalImplementationPresent()
                    );
                    onGranted.run();
                })
                .show();
    }

    private void openAdminConsoleSheet() {
        AdminConsoleBottomSheet.newInstance(new AdminConsoleBottomSheet.AdminActionListener() {
            @Override
            public void onRequestApiKeysDialog() {
                showApiKeysDialog();
            }

            @Override
            public void onAdminPolicyUpdated() {
                if (binding != null) {
                    applyAdminLockUiState(
                            VerificationEngineFactory.isCloudImplementationPresent(),
                            VerificationEngineFactory.isLocalImplementationPresent()
                    );
                }
            }

            @Override
            public void onAdminSessionLocked() {
                adminUnlocked = false;
                if (binding != null) {
                    applyAdminLockUiState(
                            VerificationEngineFactory.isCloudImplementationPresent(),
                            VerificationEngineFactory.isLocalImplementationPresent()
                    );
                    Snackbar.make(binding.getRoot(), "Admin Console locked.", Snackbar.LENGTH_SHORT).show();
                }
            }
        }).show(getChildFragmentManager(), "admin_console");
    }

    private void showApiKeysDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etGemini = new EditText(requireContext());
        etGemini.setHint("Gemini API Key (Google AI Studio Free Tier)");
        etGemini.setText(securePrefs.getUserOverrideGeminiKey());
        container.addView(etGemini);

        EditText etFactCheck = new EditText(requireContext());
        etFactCheck.setHint("Google Fact Check Key (Optional)");
        etFactCheck.setText(securePrefs.getUserOverrideFactCheckKey());
        container.addView(etFactCheck);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Encrypted API Keys")
                .setMessage("Stored locally using AES-256 EncryptedSharedPreferences. Leave blank to fall back to local.properties.")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save Keys", (d, w) -> {
                    securePrefs.setGeminiApiKey(etGemini.getText() != null ? etGemini.getText().toString() : "");
                    securePrefs.setFactCheckApiKey(etFactCheck.getText() != null ? etFactCheck.getText().toString() : "");
                    Snackbar.make(binding.getRoot(), "API keys encrypted & saved.", Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    private void shareBackupFile(File file) {
        if (file == null || !file.exists()) return;
        try {
            Uri uri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    file
            );
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "Export Verity Vault Backup"));
        } catch (Exception e) {
            Snackbar.make(binding.getRoot(), "Unable to share backup file.", Snackbar.LENGTH_SHORT).show();
        }
    }

    private void signOutUser() {
        if (VerityApplication.isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signOut();
            } catch (Exception ignored) {
            }
        }
        UserSessionManager.clearSessionOnSignOut(requireContext(), () -> {
            if (isAdded()) {
                routeToAuth();
            }
        });
    }

    private void confirmDeleteAccount() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Account & Cloud Data?")
                .setMessage("This permanently removes your Verification Vault cloud records, local database, and Firebase account.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete Everything", (d, w) -> viewModel.deleteAccountAndAllData())
                .show();
    }

    private void routeToAuth() {
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
