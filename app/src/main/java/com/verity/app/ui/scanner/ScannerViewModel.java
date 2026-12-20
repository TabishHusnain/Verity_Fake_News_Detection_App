package com.verity.app.ui.scanner;

import android.app.Application;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.verity.app.data.ai.VerificationCoordinator;
import com.verity.app.data.local.PreBunkStatsEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.LinkSecurityAnalyzer;
import com.verity.app.domain.model.ImageForensicsReport;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;
import com.verity.app.util.ImageForensicsAnalyzer;
import com.verity.app.util.QrAndVideoForensicsHelper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScannerViewModel extends AndroidViewModel {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final VerificationCoordinator coordinator = new VerificationCoordinator();

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<VerificationResult> result = new MutableLiveData<>();
    private final MutableLiveData<ImageForensicsReport> imageForensics = new MutableLiveData<>();
    private final MutableLiveData<LinkSecurityAnalyzer.LinkReport> linkReport = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public ScannerViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Boolean> observeLoading() { return loading; }
    public LiveData<VerificationResult> observeResult() { return result; }
    public LiveData<ImageForensicsReport> observeImageForensics() { return imageForensics; }
    public LiveData<LinkSecurityAnalyzer.LinkReport> observeLinkReport() { return linkReport; }
    public LiveData<String> observeError() { return errorMessage; }
    public LiveData<Integer> observeVaultCount() {
        return VerityDatabase.getInstance(getApplication()).verificationVaultDao().observeCount();
    }
    public LiveData<PreBunkStatsEntity> observePreBunkStats() {
        return VerityDatabase.getInstance(getApplication()).preBunkStatsDao().observeStats();
    }

    public void verifyClaim(String input, VerificationLens lens, ImageForensicsReport imgReport, boolean forceRefresh) {
        if (input == null || input.trim().isEmpty()) {
            errorMessage.setValue("Please enter a claim, URL, voice transcript, or image text to verify.");
            return;
        }
        loading.setValue(true);
        errorMessage.setValue(null);
        linkReport.setValue(null);

        executor.execute(() -> {
            try {
                String url = extractFirstUrl(input);
                if (!url.isEmpty()) {
                    linkReport.postValue(new LinkSecurityAnalyzer().inspectUrl(url));
                }
                VerificationRequest req = new VerificationRequest(input, lens);
                req.setImageForensics(imgReport);
                req.setForceRefresh(forceRefresh);
                VerificationResult res = coordinator.executeVerification(getApplication(), req);
                result.postValue(res);
            } catch (Exception e) {
                errorMessage.postValue(e.getMessage() != null ? e.getMessage() : "Verification failed.");
            } finally {
                loading.postValue(false);
            }
        });
    }

    public void inspectImage(Uri uri) {
        if (uri == null) return;
        loading.setValue(true);
        executor.execute(() -> {
            ImageForensicsReport report = ImageForensicsAnalyzer.inspectImageSync(getApplication(), uri);
            imageForensics.postValue(report);
            loading.postValue(false);
        });
    }

    public void inspectVideo(Uri uri) {
        if (uri == null) return;
        loading.setValue(true);
        executor.execute(() -> {
            ImageForensicsReport report = QrAndVideoForensicsHelper.inspectVideoSync(getApplication(), uri);
            imageForensics.postValue(report);
            loading.postValue(false);
        });
    }

    public void saveCurrentResultToVault(VerificationResult current) {
        if (current == null) return;
        executor.execute(() -> coordinator.saveResultToVault(getApplication(), current));
    }

    private String extractFirstUrl(String text) {
        if (text == null) return "";
        for (String tok : text.trim().split("\\s+")) {
            if (tok.startsWith("http://") || tok.startsWith("https://")) return tok;
        }
        return "";
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
