package com.verity.app.ui.main;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class SharedNavigationViewModel extends ViewModel {

    private final MutableLiveData<String> pendingClaim = new MutableLiveData<>();
    private final MutableLiveData<Uri> pendingImageUri = new MutableLiveData<>();

    public void postClaimToScan(String claim) {
        if (claim != null && !claim.trim().isEmpty()) {
            pendingClaim.setValue(claim.trim());
        }
    }

    public LiveData<String> observePendingClaim() {
        return pendingClaim;
    }

    public void consumePendingClaim() {
        pendingClaim.setValue(null);
    }

    public void postImageUriToScan(Uri uri) {
        if (uri != null) {
            pendingImageUri.setValue(uri);
        }
    }

    public LiveData<Uri> observePendingImageUri() {
        return pendingImageUri;
    }

    public void consumePendingImageUri() {
        pendingImageUri.setValue(null);
    }
}
