package com.verity.app.ui.vault;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.verity.app.R;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.local.VerificationVaultEntity;
import com.verity.app.data.remote.FirestoreVaultRepository;
import com.verity.app.data.worker.VaultSyncWorker;
import com.verity.app.databinding.FragmentVaultBinding;
import com.verity.app.domain.model.VerdictType;
import com.verity.app.ui.main.MainActivity;
import com.verity.app.ui.main.SharedNavigationViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VaultFragment extends Fragment {

    private FragmentVaultBinding binding;
    private VaultViewModel viewModel;
    private SharedNavigationViewModel sharedNavViewModel;
    private VaultAdapter adapter;

    private final List<VerificationVaultEntity> allEntries = new ArrayList<>();
    private String currentQuery = "";
    private boolean vaultUnlocked = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentVaultBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(VaultViewModel.class);
        sharedNavViewModel = new ViewModelProvider(requireActivity()).get(SharedNavigationViewModel.class);

        setupRecyclerView();
        setupFilters();
        setupListeners();

        viewModel.observeVault().observe(getViewLifecycleOwner(), list -> {
            allEntries.clear();
            if (list != null) allEntries.addAll(list);
            applyFilters();
        });

        checkBiometricLock();
    }

    private void checkBiometricLock() {
        boolean lockEnabled = new AppPrefsManager(requireContext()).isBiometricLockEnabled();
        if (!lockEnabled || vaultUnlocked) {
            binding.vaultBiometricLockOverlay.setVisibility(View.GONE);
            binding.fabAddClaim.setVisibility(View.VISIBLE);
            return;
        }
        binding.vaultBiometricLockOverlay.setVisibility(View.VISIBLE);
        binding.fabAddClaim.setVisibility(View.GONE);
        promptBiometricUnlock();
    }

    private void promptBiometricUnlock() {
        BiometricManager bm = BiometricManager.from(requireContext());
        int canAuth = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            vaultUnlocked = true;
            binding.vaultBiometricLockOverlay.setVisibility(View.GONE);
            binding.fabAddClaim.setVisibility(View.VISIBLE);
            return;
        }

        BiometricPrompt prompt = new BiometricPrompt(
                this,
                ContextCompat.getMainExecutor(requireContext()),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        vaultUnlocked = true;
                        if (binding != null) {
                            binding.vaultBiometricLockOverlay.setVisibility(View.GONE);
                            binding.fabAddClaim.setVisibility(View.VISIBLE);
                        }
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Verification Vault")
                .setSubtitle("Verify your identity to access saved fact-checks")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        try {
            prompt.authenticate(info);
        } catch (Exception e) {
            vaultUnlocked = true;
            binding.vaultBiometricLockOverlay.setVisibility(View.GONE);
            binding.fabAddClaim.setVisibility(View.VISIBLE);
        }
    }

    private void setupRecyclerView() {
        adapter = new VaultAdapter(new VaultAdapter.OnVaultItemListener() {
            @Override
            public void onItemClicked(VerificationVaultEntity item) {
                VaultDetailBottomSheet.newInstance(item, new VaultDetailBottomSheet.OnDetailActionListener() {
                    @Override
                    public void onSaveEdits(VerificationVaultEntity entity, String notes, String tags, boolean bookmarked) {
                        viewModel.updateNotesAndTags(entity, notes, tags, bookmarked);
                        Snackbar.make(binding.getRoot(), "Vault entry updated & queued for sync.", Snackbar.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onReverifyRequested(String claimText) {
                        sharedNavViewModel.postClaimToScan(claimText);
                        if (requireActivity() instanceof MainActivity) {
                            ((MainActivity) requireActivity()).navigateToScanner();
                        }
                    }
                }).show(getChildFragmentManager(), "vault_detail");
            }

            @Override
            public void onBookmarkToggled(VerificationVaultEntity item) {
                viewModel.toggleBookmark(item);
            }
        });

        binding.rvVault.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvVault.setAdapter(adapter);

        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                if (pos < 0) return;
                VerificationVaultEntity removed = adapter.getItemAt(pos);
                viewModel.markPendingDelete(removed);
                Snackbar.make(binding.getRoot(), "Deleted from Vault", Snackbar.LENGTH_LONG)
                        .setAction("Undo", v -> viewModel.restoreDeleted(removed))
                        .show();
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                View itemView = viewHolder.itemView;
                Paint bgPaint = new Paint();
                bgPaint.setColor(ContextCompat.getColor(requireContext(), R.color.verdict_false));
                Drawable trash = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete);
                if (dX < 0) {
                    c.drawRect(itemView.getRight() + dX, itemView.getTop(),
                            itemView.getRight(), itemView.getBottom(), bgPaint);
                    if (trash != null) {
                        int size = Math.round(24 * getResources().getDisplayMetrics().density);
                        int margin = Math.round(20 * getResources().getDisplayMetrics().density);
                        int top = itemView.getTop() + (itemView.getHeight() - size) / 2;
                        trash.setTint(ContextCompat.getColor(requireContext(), android.R.color.white));
                        trash.setBounds(itemView.getRight() - margin - size, top,
                                itemView.getRight() - margin, top + size);
                        trash.draw(c);
                    }
                } else if (dX > 0) {
                    c.drawRect(itemView.getLeft(), itemView.getTop(),
                            itemView.getLeft() + dX, itemView.getBottom(), bgPaint);
                }
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.rvVault);
    }

    private void setupFilters() {
        binding.searchVault.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query.trim() : "";
                applyFilters();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText.trim() : "";
                applyFilters();
                return true;
            }
        });

        binding.chipGroupVaultFilter.setOnCheckedStateChangeListener((group, checkedIds) -> applyFilters());
    }

    private void setupListeners() {
        binding.btnUnlockVault.setOnClickListener(v -> promptBiometricUnlock());
        binding.fabAddClaim.setOnClickListener(v -> showManualClaimDialog());
        binding.btnSyncVaultNow.setOnClickListener(v -> {
            if (FirestoreVaultRepository.isFirebaseSignedIn(requireContext())) {
                VaultSyncWorker.enqueueSync(requireContext());
                Snackbar.make(binding.getRoot(), "Two-way Firestore sync queued.", Snackbar.LENGTH_SHORT).show();
            } else {
                Snackbar.make(binding.getRoot(),
                        "Offline/Guest mode active. Sign in with Firebase in Auth to sync to cloud.",
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void showManualClaimDialog() {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etClaim = new EditText(requireContext());
        etClaim.setHint("Claim text or URL");
        container.addView(etClaim);

        EditText etTags = new EditText(requireContext());
        etTags.setHint("Tags (e.g. Health, WhatsApp)");
        container.addView(etTags);

        EditText etNotes = new EditText(requireContext());
        etNotes.setHint("Research notes");
        container.addView(etNotes);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Manual Claim")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (d, w) -> {
                    String c = etClaim.getText() != null ? etClaim.getText().toString().trim() : "";
                    if (c.isEmpty()) return;
                    String t = etTags.getText() != null ? etTags.getText().toString().trim() : "";
                    String n = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
                    viewModel.addManualClaim(c, n, t);
                })
                .show();
    }

    private void applyFilters() {
        int chipId = binding.chipGroupVaultFilter.getCheckedChipId();
        String lowerQuery = currentQuery.toLowerCase(Locale.US);
        List<VerificationVaultEntity> filtered = new ArrayList<>();

        for (VerificationVaultEntity e : allEntries) {
            VerdictType vt = VerdictType.fromString(e.verdict);
            boolean chipMatches = true;
            if (chipId == R.id.chipFilterVerified) chipMatches = (vt == VerdictType.VERIFIED);
            else if (chipId == R.id.chipFilterMisleading) chipMatches = (vt == VerdictType.MISLEADING);
            else if (chipId == R.id.chipFilterFalse) chipMatches = (vt == VerdictType.FABRICATED);
            else if (chipId == R.id.chipFilterInsufficient) chipMatches = (vt == VerdictType.INSUFFICIENT_EVIDENCE);
            else if (chipId == R.id.chipFilterBookmarked) chipMatches = e.bookmarked;

            boolean queryMatches = lowerQuery.isEmpty()
                    || (e.claimText != null && e.claimText.toLowerCase(Locale.US).contains(lowerQuery))
                    || (e.tagsCsv != null && e.tagsCsv.toLowerCase(Locale.US).contains(lowerQuery))
                    || (e.notes != null && e.notes.toLowerCase(Locale.US).contains(lowerQuery));

            if (chipMatches && queryMatches) {
                filtered.add(e);
            }
        }

        adapter.submitList(filtered);
        binding.vaultEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        binding.rvVault.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
