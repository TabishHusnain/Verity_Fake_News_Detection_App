package com.verity.app.ui.radar;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.verity.app.data.local.RumorRadarDao;
import com.verity.app.data.local.RumorRadarEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.remote.CibPatternAnalyzer;
import com.verity.app.data.remote.RumorRadarClient;
import com.verity.app.domain.model.CibAnalysisResult;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RadarViewModel extends AndroidViewModel {

    private final RumorRadarDao radarDao;
    private final RumorRadarClient radarClient = new RumorRadarClient();
    private final CibPatternAnalyzer cibAnalyzer = new CibPatternAnalyzer();
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    private final MutableLiveData<Boolean> refreshing = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> cibLoading = new MutableLiveData<>(false);
    private final MutableLiveData<CibAnalysisResult> cibResult = new MutableLiveData<>();

    public RadarViewModel(@NonNull Application application) {
        super(application);
        this.radarDao = VerityDatabase.getInstance(application).rumorRadarDao();
    }

    public LiveData<List<RumorRadarEntity>> observeRadarFeed() {
        return radarDao.observeAll();
    }

    public LiveData<Boolean> observeRefreshing() { return refreshing; }
    public LiveData<Boolean> observeCibLoading() { return cibLoading; }
    public LiveData<CibAnalysisResult> observeCibResult() { return cibResult; }

    public void refreshFeeds() {
        refreshing.setValue(true);
        executor.execute(() -> {
            List<RumorRadarEntity> live = radarClient.fetchLiveFeeds();
            if (!live.isEmpty()) {
                radarDao.clearAll();
                radarDao.insertAll(live);
            } else if (radarDao.getAllSync().isEmpty()) {
                // Bundled fallback ONLY for first-run offline launches
                List<RumorRadarEntity> fallback = radarClient.loadBundledFallback(getApplication());
                if (!fallback.isEmpty()) {
                    radarDao.insertAll(fallback);
                }
            }
            refreshing.postValue(false);
        });
    }

    public void analyzeCib(String input) {
        cibLoading.setValue(true);
        executor.execute(() -> {
            CibAnalysisResult res = cibAnalyzer.analyze(input);
            cibResult.postValue(res);
            cibLoading.postValue(false);
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
