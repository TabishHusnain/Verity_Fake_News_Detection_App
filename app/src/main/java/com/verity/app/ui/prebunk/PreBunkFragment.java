package com.verity.app.ui.prebunk;

import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.verity.app.R;
import com.verity.app.databinding.FragmentPrebunkBinding;
import com.verity.app.domain.model.PreBunkQuestion;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class PreBunkFragment extends Fragment {

    private static final Set<String> RAGE_WORDS = new HashSet<>(Arrays.asList(
            "urgent", "shocking", "secret", "exposed", "furious", "miracle", "alert",
            "deleted", "hoax", "conspiracy", "scam", "freeze", "tonight", "guaranteed", "panic"
    ));

    private FragmentPrebunkBinding binding;
    private PreBunkViewModel viewModel;

    private List<PreBunkQuestion> questions;
    private int currentIndex = 0;
    private boolean fakeIsOptionA = true;
    private boolean gameRunning = false;
    private boolean awaitingNext = false;

    private int score = 0;
    private int combo = 1;
    private int maxCombo = 1;
    private int correctCount = 0;
    private CountDownTimer timer;
    private final Random random = new Random();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPrebunkBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(PreBunkViewModel.class);
        questions = viewModel.loadShuffledQuestions();

        viewModel.observeStats().observe(getViewLifecycleOwner(), stats -> {
            if (stats == null) return;
            binding.tvPreBunkRank.setText("Rank: " + PreBunkViewModel.computeRank(stats.highScore));
            binding.tvPreBunkStats.setText("High Score: " + stats.highScore
                    + " • Daily Streak: " + stats.dailyStreak + " days");
        });

        binding.preBunkTimerRing.updateTimer(60, 1f);
        binding.btnStartPreBunk.setOnClickListener(v -> startChallenge());
        binding.cardOptionA.setOnClickListener(v -> onAnswerSelected(true));
        binding.cardOptionB.setOnClickListener(v -> onAnswerSelected(false));

        setupClickbaitSandbox();
    }

    private void startChallenge() {
        if (questions == null || questions.isEmpty()) {
            questions = viewModel.loadShuffledQuestions();
        }
        currentIndex = 0;
        score = 0;
        combo = 1;
        maxCombo = 1;
        correctCount = 0;
        gameRunning = true;
        awaitingNext = false;

        binding.btnStartPreBunk.setVisibility(View.GONE);
        binding.gamePlayContainer.setVisibility(View.VISIBLE);
        binding.tvTechniqueReveal.setVisibility(View.GONE);
        binding.tvGamePrompt.setText("Tap the MANIPULATIVE / FABRICATED headline:");
        updateScoreHud();
        showCurrentQuestion();

        if (timer != null) timer.cancel();
        timer = new CountDownTimer(60_000L, 250L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding == null) return;
                int secs = (int) Math.ceil(millisUntilFinished / 1000.0);
                binding.preBunkTimerRing.updateTimer(secs, millisUntilFinished / 60_000f);
            }

            @Override
            public void onFinish() {
                finishChallenge();
            }
        }.start();
    }

    private void showCurrentQuestion() {
        if (questions.isEmpty()) return;
        if (currentIndex >= questions.size()) currentIndex = 0;
        PreBunkQuestion q = questions.get(currentIndex);
        fakeIsOptionA = random.nextBoolean();

        binding.tvOptionA.setText(fakeIsOptionA ? q.getFakeHeadline() : q.getRealHeadline());
        binding.tvOptionB.setText(fakeIsOptionA ? q.getRealHeadline() : q.getFakeHeadline());
        binding.tvTechniqueReveal.setVisibility(View.GONE);
        awaitingNext = false;
    }

    private void onAnswerSelected(boolean choseA) {
        if (!gameRunning || awaitingNext || questions.isEmpty()) return;
        awaitingNext = true;
        PreBunkQuestion q = questions.get(currentIndex);
        boolean correct = (choseA == fakeIsOptionA);

        if (correct) {
            score += 50 * combo;
            combo = Math.min(5, combo + 1);
            if (combo > maxCombo) maxCombo = combo;
            correctCount++;
            binding.getRoot().performHapticFeedback(HapticFeedbackConstants.CONFIRM);
            binding.preBunkTimerRing.triggerComboPulse();
            binding.tvTechniqueReveal.setText("Correct! Technique: " + q.getTechnique() + "\n" + q.getExplanation());
            binding.tvTechniqueReveal.setBackgroundTintList(
                    ContextCompat.getColorStateList(requireContext(), R.color.verdict_verified_bg));
        } else {
            combo = 1;
            binding.getRoot().performHapticFeedback(HapticFeedbackConstants.REJECT);
            binding.tvTechniqueReveal.setText("Missed — Technique: " + q.getTechnique() + "\n" + q.getExplanation());
            binding.tvTechniqueReveal.setBackgroundTintList(
                    ContextCompat.getColorStateList(requireContext(), R.color.verdict_false_bg));
        }
        binding.tvTechniqueReveal.setVisibility(View.VISIBLE);
        updateScoreHud();

        binding.getRoot().postDelayed(() -> {
            if (binding == null || !gameRunning) return;
            currentIndex++;
            showCurrentQuestion();
        }, 1600L);
    }

    private void updateScoreHud() {
        binding.tvGameScoreCombo.setText("Score: " + score + " • x" + combo);
    }

    private void finishChallenge() {
        gameRunning = false;
        if (binding == null) return;
        binding.preBunkTimerRing.updateTimer(0, 0f);
        binding.gamePlayContainer.setVisibility(View.GONE);
        binding.btnStartPreBunk.setVisibility(View.VISIBLE);
        binding.btnStartPreBunk.setText("Play Again (60s)");
        binding.tvGamePrompt.setText("Time's up! Final Score: " + score + " (" + correctCount + " spotted, max x" + maxCombo + " combo)");
        viewModel.recordGameSession(score, correctCount, maxCombo);
    }

    private void setupClickbaitSandbox() {
        binding.etSandboxInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                analyzeSandboxText(s != null ? s.toString() : "");
            }
        });
    }

    private void analyzeSandboxText(String text) {
        if (text.trim().isEmpty()) {
            binding.progressRageBait.setProgress(0);
            binding.tvSandboxHighlights.setText("Rage-Bait Score: 0/100");
            return;
        }

        int rageScore = 0;
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        String[] tokens = text.split("(?<=\\s)|(?=\\s)");
        int highlightBg = ContextCompat.getColor(requireContext(), R.color.verdict_false_bg);
        int highlightFg = ContextCompat.getColor(requireContext(), R.color.verdict_false);

        for (String tok : tokens) {
            String clean = tok.replaceAll("[^a-zA-Z0-9]", "");
            boolean isRageWord = RAGE_WORDS.contains(clean.toLowerCase(Locale.US));
            boolean isAllCaps = clean.length() >= 3 && clean.equals(clean.toUpperCase(Locale.US))
                    && clean.matches(".*[A-Z].*");

            int start = ssb.length();
            ssb.append(tok);
            int end = ssb.length();

            if (isRageWord || isAllCaps) {
                rageScore += isRageWord ? 22 : 16;
                ssb.setSpan(new BackgroundColorSpan(highlightBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ssb.setSpan(new ForegroundColorSpan(highlightFg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        if (text.contains("!!")) rageScore += 15;
        rageScore = Math.min(100, rageScore);

        binding.progressRageBait.setProgress(rageScore);
        int indColor = rageScore >= 60 ? R.color.verdict_false
                : (rageScore >= 30 ? R.color.verdict_misleading : R.color.verdict_verified);
        binding.progressRageBait.setIndicatorColor(ContextCompat.getColor(requireContext(), indColor));

        SpannableStringBuilder out = new SpannableStringBuilder("Rage-Bait Score: " + rageScore + "/100\n");
        out.append(ssb);
        binding.tvSandboxHighlights.setText(out);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (timer != null) timer.cancel();
        binding = null;
    }
}
