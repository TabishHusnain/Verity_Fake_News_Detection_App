package com.verity.app.ui.prebunk;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.verity.app.data.local.PreBunkStatsDao;
import com.verity.app.data.local.PreBunkStatsEntity;
import com.verity.app.data.local.VerityDatabase;
import com.verity.app.data.worker.VaultSyncWorker;
import com.verity.app.domain.model.PreBunkQuestion;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PreBunkViewModel extends AndroidViewModel {

    private final PreBunkStatsDao statsDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public PreBunkViewModel(@NonNull Application application) {
        super(application);
        this.statsDao = VerityDatabase.getInstance(application).preBunkStatsDao();
    }

    public LiveData<PreBunkStatsEntity> observeStats() {
        return statsDao.observeStats();
    }

    public List<PreBunkQuestion> loadShuffledQuestions() {
        List<PreBunkQuestion> list = new ArrayList<>();
        try (InputStream is = getApplication().getAssets().open("prebunk_questions.json");
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            Type type = new TypeToken<List<PreBunkQuestion>>() {}.getType();
            List<PreBunkQuestion> parsed = new Gson().fromJson(reader, type);
            if (parsed != null) list.addAll(parsed);
        } catch (Exception ignored) {
        }
        Collections.shuffle(list);
        return list;
    }

    public void recordGameSession(int sessionScore, int correctCount, int maxCombo) {
        executor.execute(() -> {
            PreBunkStatsEntity stats = statsDao.getStatsSync();
            if (stats == null) stats = new PreBunkStatsEntity();

            stats.totalPlayed += 1;
            stats.totalCorrect += correctCount;
            if (sessionScore > stats.highScore) stats.highScore = sessionScore;
            if (maxCombo > stats.bestStreak) stats.bestStreak = maxCombo;

            long today = LocalDate.now().toEpochDay();
            if (stats.lastPlayedEpochDay == today - 1) {
                stats.dailyStreak += 1;
            } else if (stats.lastPlayedEpochDay != today) {
                stats.dailyStreak = 1;
            }
            stats.lastPlayedEpochDay = today;

            statsDao.upsert(stats);
            VaultSyncWorker.enqueueSync(getApplication());
        });
    }

    public static String computeRank(int highScore) {
        if (highScore >= 600) return "Master Truth Sentinel";
        if (highScore >= 350) return "Senior Media Forensics Analyst";
        if (highScore >= 150) return "Truth Detective";
        return "Junior Fact Checker";
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
