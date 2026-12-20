package com.verity.app.ui.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import com.verity.app.R;
import com.verity.app.data.local.RumorRadarEntity;
import com.verity.app.data.local.SecurePrefsManager;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.databinding.BottomSheetAdminConsoleBinding;
import com.verity.app.util.HashUtils;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.Executors;

public class AdminConsoleBottomSheet extends BottomSheetDialogFragment {

    public interface AdminActionListener {
        void onRequestApiKeysDialog();
        void onAdminPolicyUpdated();
        void onAdminSessionLocked();
    }

    private BottomSheetAdminConsoleBinding binding;
    private SecurePrefsManager securePrefs;
    private AdminActionListener listener;

    public static AdminConsoleBottomSheet newInstance(AdminActionListener listener) {
        AdminConsoleBottomSheet sheet = new AdminConsoleBottomSheet();
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetAdminConsoleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        securePrefs = new SecurePrefsManager(requireContext());

        binding.switchAdminLockEngine.setChecked(securePrefs.isAdminEngineLocked());
        binding.switchAdminLockEngine.setOnCheckedChangeListener((btn, checked) -> {
            securePrefs.setAdminEngineLocked(checked);
            if (listener != null) listener.onAdminPolicyUpdated();
        });

        binding.btnAdminApiKeys.setOnClickListener(v -> {
            if (listener != null) listener.onRequestApiKeysDialog();
        });

        binding.btnPublishBulletin.setOnClickListener(v -> publishBulletin());
        binding.btnAddDomainRule.setOnClickListener(v -> addDomainRule());
        binding.btnClearDomainRules.setOnClickListener(v -> {
            DomainCredibilityRegistry.clearCustomRules(requireContext());
            renderDomainRules();
            Snackbar.make(binding.getRoot(), "Custom domain overrides cleared.", Snackbar.LENGTH_SHORT).show();
        });

        binding.btnPurgeCache.setOnClickListener(v -> {
            Executors.newSingleThreadExecutor().execute(() ->
                    VerityDatabase.getInstance(requireContext()).cachedVerificationDao().clearAll());
            Snackbar.make(binding.getRoot(), "24-hour SHA-256 cache purged.", Snackbar.LENGTH_SHORT).show();
        });

        binding.btnLockAdmin.setOnClickListener(v -> {
            if (listener != null) listener.onAdminSessionLocked();
            dismiss();
        });

        renderDomainRules();
    }

    private void publishBulletin() {
        String title = binding.etAdminBulletinTitle.getText() != null
                ? binding.etAdminBulletinTitle.getText().toString().trim() : "";
        String summary = binding.etAdminBulletinSummary.getText() != null
                ? binding.etAdminBulletinSummary.getText().toString().trim() : "";
        if (title.isEmpty()) {
            Snackbar.make(binding.getRoot(), "Enter an alert title first.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        RumorRadarEntity entity = new RumorRadarEntity();
        entity.id = HashUtils.sha256("admin_" + title + "_" + System.currentTimeMillis());
        entity.title = "[ADMIN ALERT] " + title;
        entity.summary = summary.isEmpty() ? "Verified editorial advisory published by Verity Admin." : summary;
        entity.source = "Verity Admin Desk";
        entity.url = "";
        entity.category = "Admin Advisory";
        entity.publishedAt = "Live Advisory";
        entity.fetchedAtMillis = System.currentTimeMillis();

        Executors.newSingleThreadExecutor().execute(() ->
                VerityDatabase.getInstance(requireContext()).rumorRadarDao().insertAll(Collections.singletonList(entity)));

        binding.etAdminBulletinTitle.setText("");
        binding.etAdminBulletinSummary.setText("");
        Snackbar.make(binding.getRoot(), "Bulletin published to Rumor Radar.", Snackbar.LENGTH_SHORT).show();
    }

    private void addDomainRule() {
        String host = binding.etAdminDomainHost.getText() != null
                ? binding.etAdminDomainHost.getText().toString().trim() : "";
        if (host.isEmpty()) return;

        int checked = binding.chipGroupAdminTier.getCheckedChipId();
        String tier = DomainCredibilityRegistry.TIER_HIGH;
        if (checked == R.id.chipTierSatire) tier = DomainCredibilityRegistry.TIER_SATIRE;
        else if (checked == R.id.chipTierLow) tier = DomainCredibilityRegistry.TIER_LOW;

        DomainCredibilityRegistry.addCustomRule(requireContext(), host, tier);
        binding.etAdminDomainHost.setText("");
        renderDomainRules();
        Snackbar.make(binding.getRoot(), "Domain override saved: " + host, Snackbar.LENGTH_SHORT).show();
    }

    private void renderDomainRules() {
        Map<String, String> rules = DomainCredibilityRegistry.getCustomRulesSnapshot();
        if (rules.isEmpty()) {
            binding.tvActiveDomainRules.setText("Active custom overrides: None");
            return;
        }
        StringBuilder sb = new StringBuilder("Active custom overrides:\n");
        for (Map.Entry<String, String> e : rules.entrySet()) {
            sb.append("• ").append(e.getKey()).append(" → ").append(e.getValue()).append("\n");
        }
        binding.tvActiveDomainRules.setText(sb.toString().trim());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
