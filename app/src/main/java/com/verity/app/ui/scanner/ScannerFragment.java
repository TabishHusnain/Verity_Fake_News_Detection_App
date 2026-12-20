package com.verity.app.ui.scanner;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.verity.app.R;
import com.verity.app.data.ai.VerificationEngineFactory;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.data.remote.LinkSecurityAnalyzer;
import com.verity.app.databinding.FragmentScannerBinding;
import com.verity.app.domain.model.CitedSentence;
import com.verity.app.domain.model.CommunityConsensus;
import com.verity.app.domain.model.EvidenceItem;
import com.verity.app.domain.model.ImageForensicsReport;
import com.verity.app.domain.model.VerdictType;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationResult;
import com.verity.app.ui.main.SharedNavigationViewModel;
import com.verity.app.ui.reader.SafeReaderActivity;
import com.verity.app.util.ClipboardHelper;
import com.verity.app.util.FactCardShareHelper;
import com.verity.app.util.FallacyDetector;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ScannerFragment extends Fragment {

    private FragmentScannerBinding binding;
    private ScannerViewModel viewModel;
    private SharedNavigationViewModel sharedNavViewModel;
    private ReasoningTraceAdapter traceAdapter;

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;
    private boolean isListening = false;

    private ImageForensicsReport latestImageReport;
    private boolean showingElaHeatmap = false;
    private VerificationResult latestResult;
    private String detectedClipboardText = "";

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    viewModel.inspectImage(uri);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickVideoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    viewModel.inspectVideo(uri);
                }
            });

    private final ActivityResultLauncher<String> micPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startVoiceCapture();
                } else {
                    Snackbar.make(binding.getRoot(), "Microphone permission required for voice verification.", Snackbar.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentScannerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(ScannerViewModel.class);
        sharedNavViewModel = new ViewModelProvider(requireActivity()).get(SharedNavigationViewModel.class);

        traceAdapter = new ReasoningTraceAdapter();
        binding.rvReasoningTrace.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvReasoningTrace.setAdapter(traceAdapter);

        initTts();
        setupListeners();
        observeState();
        updateActiveEngineLabel();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateActiveEngineLabel();
        if (binding != null) {
            binding.getRoot().post(() -> {
                if (binding != null) checkClipboardBanner();
            });
        }
    }

    private void updateActiveEngineLabel() {
        try {
            String name = VerificationEngineFactory.getActiveEngine(requireContext()).getEngineName();
            binding.tvActiveEnginePill.setText("Engine: " + name);
        } catch (Exception e) {
            binding.tvActiveEnginePill.setText("Engine: Unavailable");
        }
    }

    private void checkClipboardBanner() {
        String clip = ClipboardHelper.readPrimaryClipboardText(requireContext());
        String current = binding.etClaimInput.getText() != null ? binding.etClaimInput.getText().toString().trim() : "";
        if (!clip.isEmpty() && clip.length() > 6 && !clip.equals(current)) {
            detectedClipboardText = clip;
            binding.tvClipboardPreview.setText("Copied text: \"" + clip + "\"");
            binding.cardClipboardBanner.setVisibility(View.VISIBLE);
        } else {
            binding.cardClipboardBanner.setVisibility(View.GONE);
        }
    }

    private void initTts() {
        textToSpeech = new TextToSpeech(requireContext().getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                textToSpeech.setLanguage(Locale.US);
                ttsReady = true;
            }
        });
    }

    private void setupListeners() {
        binding.btnVerifyClipboard.setOnClickListener(v -> {
            if (!detectedClipboardText.isEmpty()) {
                binding.etClaimInput.setText(detectedClipboardText);
                binding.cardClipboardBanner.setVisibility(View.GONE);
                runVerification(false);
            }
        });

        binding.btnVerifyClaim.setOnClickListener(v -> runVerification(false));
        binding.btnRerunLive.setOnClickListener(v -> runVerification(true));

        binding.btnInspectImage.setOnClickListener(v ->
                pickImageLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        binding.btnInspectVideo.setOnClickListener(v ->
                pickVideoLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE)
                        .build()));

        binding.btnOpenSafeReader.setOnClickListener(v -> {
            String raw = binding.etClaimInput.getText() != null ? binding.etClaimInput.getText().toString().trim() : "";
            String url = extractFirstUrl(raw);
            if (url.isEmpty()) {
                Snackbar.make(binding.getRoot(), "Paste a http/https link to open in Safe Reader.", Snackbar.LENGTH_SHORT).show();
            } else {
                SafeReaderActivity.open(requireContext(), url);
            }
        });

        binding.btnReverseImageLens.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")));
            } catch (Exception ignored) {
            }
        });

        binding.btnVoiceClaim.setOnClickListener(v -> {
            if (isListening) {
                stopVoiceCapture();
            } else if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                startVoiceCapture();
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });

        binding.btnListenTts.setOnClickListener(v -> speakCurrentVerdict());
        binding.btnShareFactCard.setOnClickListener(v -> {
            if (latestResult != null) {
                FactCardShareHelper.shareFactCard(requireContext(), latestResult);
            }
        });
        binding.btnSaveVault.setOnClickListener(v -> {
            if (latestResult != null) {
                viewModel.saveCurrentResultToVault(latestResult);
                Snackbar.make(binding.getRoot(), "Saved to Verification Vault", Snackbar.LENGTH_SHORT).show();
            }
        });
        binding.btnToggleElaHeatmap.setOnClickListener(v -> toggleElaPreview());
        binding.btnDebateReplay.setOnClickListener(v -> {
            if (latestResult != null) {
                DebateReplayBottomSheet.newInstance(latestResult)
                        .show(getChildFragmentManager(), "debate_replay");
            }
        });
        binding.btnDraftPoliteReply.setOnClickListener(v -> draftAndCopyPoliteReply());

        binding.chipDemoHealth.setOnClickListener(v -> {
            binding.chipLensHealth.setChecked(true);
            binding.etClaimInput.setText("DOCTORS FURIOUS: One miracle kitchen spice cures all diabetes in 48 hours!");
            runVerification(false);
        });
        binding.chipDemoFinance.setOnClickListener(v -> {
            binding.chipLensFinance.setChecked(true);
            binding.etClaimInput.setText("URGENT LEAK: Share before deleted! Banks will freeze all personal accounts tonight!");
            runVerification(false);
        });
        binding.chipDemoVerified.setOnClickListener(v -> {
            binding.chipLensGeneral.setChecked(true);
            binding.etClaimInput.setText("Water boils at 100 degrees Celsius at standard sea-level atmospheric pressure.");
            runVerification(false);
        });
        binding.chipOpenCompare.setOnClickListener(v ->
                ClaimCompareBottomSheet.newInstance().show(getChildFragmentManager(), "claim_compare"));
    }

    private void observeState() {
        sharedNavViewModel.observePendingClaim().observe(getViewLifecycleOwner(), claim -> {
            if (claim != null && !claim.trim().isEmpty()) {
                binding.etClaimInput.setText(claim);
                sharedNavViewModel.consumePendingClaim();
                runVerification(false);
            }
        });

        sharedNavViewModel.observePendingImageUri().observe(getViewLifecycleOwner(), uri -> {
            if (uri != null) {
                sharedNavViewModel.consumePendingImageUri();
                viewModel.inspectImage(uri);
            }
        });

        viewModel.observeLoading().observe(getViewLifecycleOwner(), isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.cardShimmerLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnVerifyClaim.setEnabled(!loading);
        });

        viewModel.observeError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                Snackbar.make(binding.getRoot(), err, Snackbar.LENGTH_LONG).show();
            }
        });

        viewModel.observeImageForensics().observe(getViewLifecycleOwner(), report -> {
            if (report == null) return;
            latestImageReport = report;
            showingElaHeatmap = false;
            binding.cardImageForensics.setVisibility(View.VISIBLE);
            if (report.getOriginalPreviewBitmap() != null) {
                binding.ivForensicsPreview.setVisibility(View.VISIBLE);
                binding.ivForensicsPreview.setImageBitmap(report.getOriginalPreviewBitmap());
                boolean hasEla = report.getElaHeatmapBitmap() != null;
                binding.btnToggleElaHeatmap.setVisibility(hasEla ? View.VISIBLE : View.GONE);
                binding.btnToggleElaHeatmap.setText("View ELA Tampering Heatmap");
            } else {
                binding.ivForensicsPreview.setVisibility(View.GONE);
                binding.btnToggleElaHeatmap.setVisibility(View.GONE);
            }
            StringBuilder info = new StringBuilder();
            info.append(report.getForensicSummary()).append("\n\n");
            for (String f : report.getExifFindings()) {
                info.append("• ").append(f).append("\n");
            }
            binding.tvImageForensicsDetails.setText(info.toString().trim());
            if (!report.getExtractedText().isEmpty()) {
                binding.etClaimInput.setText(report.getExtractedText());
            }
        });

        viewModel.observeLinkReport().observe(getViewLifecycleOwner(), linkRep -> {
            if (linkRep == null) {
                binding.cardLinkSecurity.setVisibility(View.GONE);
                return;
            }
            binding.cardLinkSecurity.setVisibility(View.VISIBLE);
            binding.tvLinkRiskBadge.setText(linkRep.riskLabel);
            boolean highRisk = "High Risk".equals(linkRep.riskLabel);
            boolean caution = "Caution".equals(linkRep.riskLabel);
            int colorRes = highRisk ? R.color.verdict_false : (caution ? R.color.verdict_misleading : R.color.verdict_verified);
            int bgRes = highRisk ? R.color.verdict_false_bg : (caution ? R.color.verdict_misleading_bg : R.color.verdict_verified_bg);
            binding.tvLinkRiskBadge.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
            binding.tvLinkRiskBadge.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), bgRes));

            StringBuilder sb = new StringBuilder();
            sb.append("Final Destination: ").append(linkRep.finalUrl).append("\n");
            if (linkRep.redirectHops.size() > 1) {
                sb.append("Redirect Hops: ").append(linkRep.redirectHops.size() - 1).append("\n");
            }
            for (String f : linkRep.securityFlags) {
                sb.append("• ").append(f).append("\n");
            }
            binding.tvLinkSecurityDetails.setText(sb.toString().trim());
        });

        viewModel.observeResult().observe(getViewLifecycleOwner(), res -> {
            if (res == null) return;
            latestResult = res;
            renderVerificationResult(res);
            binding.tvDashScans.setText(new AppPrefsManager(requireContext()).getTotalScans() + "\nVerified");
            if (new AppPrefsManager(requireContext()).isAutoTtsEnabled()) {
                speakCurrentVerdict();
            }
        });

        binding.tvDashScans.setText(new AppPrefsManager(requireContext()).getTotalScans() + "\nVerified");
        viewModel.observeVaultCount().observe(getViewLifecycleOwner(), count ->
                binding.tvDashVault.setText((count != null ? count : 0) + "\nVault"));
        viewModel.observePreBunkStats().observe(getViewLifecycleOwner(), stats ->
                binding.tvDashStreak.setText((stats != null ? stats.dailyStreak : 0) + "d\nStreak"));
    }

    private void runVerification(boolean forceRefresh) {
        String text = binding.etClaimInput.getText() != null ? binding.etClaimInput.getText().toString().trim() : "";
        VerificationLens lens = selectedLens();
        binding.resultContainer.setVisibility(View.GONE);
        viewModel.verifyClaim(text, lens, latestImageReport, forceRefresh);
    }

    private VerificationLens selectedLens() {
        int id = binding.chipGroupLens.getCheckedChipId();
        if (id == R.id.chipLensHealth) return VerificationLens.HEALTH_MEDICAL;
        if (id == R.id.chipLensFinance) return VerificationLens.FINANCE_CRYPTO;
        if (id == R.id.chipLensElections) return VerificationLens.ELECTIONS_POLICY;
        return VerificationLens.GENERAL;
    }

    private void renderVerificationResult(VerificationResult res) {
        binding.resultContainer.setVisibility(View.VISIBLE);
        binding.cacheHeaderRow.setVisibility(res.isFromCache() ? View.VISIBLE : View.GONE);

        binding.credibilityGaugeView.setScoreAnimated(res.getScore());

        VerdictType verdict = res.getVerdict() != null ? res.getVerdict() : VerdictType.INSUFFICIENT_EVIDENCE;
        binding.tvVerdictBadge.setText(verdict.getDisplayLabel());
        binding.tvVerdictBadge.setTextColor(ContextCompat.getColor(requireContext(), verdict.getColorRes()));
        binding.tvVerdictBadge.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), verdict.getBgColorRes()));

        String langSuffix = (res.getDetectedLanguage() != null && !res.getDetectedLanguage().isEmpty())
                ? " • Language: " + res.getDetectedLanguage() : "";
        binding.tvConfidenceInfo.setText("Source Strength: " + res.getEvidenceConfidence() + "% • "
                + res.getLensUsed().getDisplayName() + langSuffix);
        binding.tvResultEngine.setText("Checked using " + res.getEngineLabel());
        binding.getRoot().performHapticFeedback(HapticFeedbackConstants.CONFIRM);

        CommunityConsensus cc = res.getCommunityConsensus();
        if (cc != null && cc.hasData()) {
            binding.tvCommunityConsensus.setVisibility(View.VISIBLE);
            binding.tvCommunityConsensus.setText("Community Consensus: " + cc.totalChecks
                    + " checks (Verified: " + cc.verifiedCount + " • Misleading: " + cc.misleadingCount
                    + " • False: " + cc.falseCount + ")");
        } else {
            binding.tvCommunityConsensus.setVisibility(View.GONE);
        }

        renderInteractiveVerdictSentences(res);
        renderForensicRadarAndFallacies(res);
        traceAdapter.submitList(res.getReasoningStepsList());

        if (res.getScore() >= 75) {
            binding.truthParticleOverlay.burst(ContextCompat.getColor(requireContext(), R.color.verdict_verified));
        } else if (res.getScore() <= 30) {
            binding.truthParticleOverlay.burst(ContextCompat.getColor(requireContext(), R.color.verdict_false));
        }
    }

    private void renderForensicRadarAndFallacies(VerificationResult res) {
        List<FallacyDetector.FallacyFinding> fallacies = FallacyDetector.analyze(res.getClaimText());
        int score = res.getScore();
        int conf = res.getEvidenceConfidence();
        int authority = Math.min(100, Math.max(20, (res.getEvidenceItems() != null && !res.getEvidenceItems().isEmpty()) ? 85 : 38));
        int grounding = conf;
        int neutrality = Math.max(15, 95 - fallacies.size() * 20);
        int contextScore = Math.min(100, Math.max(25, (score + conf) / 2));
        int safety = Math.max(15, 92 - (res.getRedFlags() != null ? res.getRedFlags().size() * 15 : 0));

        binding.biasRadarChartView.setScoresAnimated(authority, grounding, neutrality, contextScore, safety);

        binding.chipGroupFallacies.removeAllViews();
        if (fallacies.isEmpty()) {
            binding.tvFallacyDetail.setText("No tricky or manipulative language found in this text.");
        } else {
            binding.tvFallacyDetail.setText("Tap any badge above to see why it was flagged.");
            for (FallacyDetector.FallacyFinding finding : fallacies) {
                Chip chip = new Chip(requireContext());
                chip.setText(finding.name);
                chip.setTextSize(11f);
                chip.setChipBackgroundColorResource(R.color.verdict_misleading_bg);
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.verdict_misleading));
                chip.setOnClickListener(v -> binding.tvFallacyDetail.setText(finding.name + ": " + finding.explanation));
                binding.chipGroupFallacies.addView(chip);
            }
        }
    }

    private void toggleElaPreview() {
        if (latestImageReport == null) return;
        showingElaHeatmap = !showingElaHeatmap;
        if (showingElaHeatmap && latestImageReport.getElaHeatmapBitmap() != null) {
            binding.ivForensicsPreview.setImageBitmap(latestImageReport.getElaHeatmapBitmap());
            binding.btnToggleElaHeatmap.setText("View Original Screenshot");
        } else if (latestImageReport.getOriginalPreviewBitmap() != null) {
            binding.ivForensicsPreview.setImageBitmap(latestImageReport.getOriginalPreviewBitmap());
            binding.btnToggleElaHeatmap.setText("View ELA Tampering Heatmap");
        }
    }

    private void draftAndCopyPoliteReply() {
        if (latestResult == null) return;
        String sourceUrl = "";
        if (latestResult.getEvidenceItems() != null && !latestResult.getEvidenceItems().isEmpty()) {
            for (EvidenceItem item : latestResult.getEvidenceItems()) {
                if (item.getUrl() != null && !item.getUrl().isEmpty()) {
                    sourceUrl = item.getUrl();
                    break;
                }
            }
        }
        String reply = "Hey, just sharing a quick check on this before we pass it on — independent sources rate this as \""
                + latestResult.getVerdict().getDisplayLabel() + "\" (" + latestResult.getScore() + "/100). "
                + latestResult.getSummary()
                + (sourceUrl.isEmpty() ? "" : " Reference: " + sourceUrl);

        ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Verity Polite Reply", reply));
        }
        Snackbar.make(binding.getRoot(), "Polite reply copied to clipboard.", Snackbar.LENGTH_LONG)
                .setAction("Share", v -> {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_TEXT, reply);
                    startActivity(Intent.createChooser(send, "Send Polite Fact-Check Reply"));
                })
                .show();
    }

    private void renderInteractiveVerdictSentences(VerificationResult res) {
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        if (res.getSentencesList() == null || res.getSentencesList().isEmpty()) {
            binding.tvVerdictSentences.setText(res.getSummary());
            return;
        }
        int linkColor = ContextCompat.getColor(requireContext(), R.color.verity_primary);
        for (int i = 0; i < res.getSentencesList().size(); i++) {
            CitedSentence cs = res.getSentencesList().get(i);
            String sentence = cs.getSentenceText() + " [" + cs.getCitationIndex() + "]";
            int start = ssb.length();
            ssb.append(sentence);
            int end = ssb.length();
            final int citationIdx = cs.getCitationIndex();
            ssb.setSpan(new ClickableSpan() {
                @Override
                public void onClick(@NonNull View widget) {
                    int pos = traceAdapter.findPositionByCitationIndex(citationIdx);
                    binding.scrollScanner.post(() -> {
                        binding.scrollScanner.smoothScrollTo(0, binding.rvReasoningTrace.getTop());
                        traceAdapter.flashHighlightAt(pos);
                    });
                }

                @Override
                public void updateDrawState(@NonNull TextPaint ds) {
                    ds.setColor(linkColor);
                    ds.setUnderlineText(false);
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

            if (i < res.getSentencesList().size() - 1) {
                ssb.append(" ");
            }
        }
        binding.tvVerdictSentences.setText(ssb);
        binding.tvVerdictSentences.setMovementMethod(LinkMovementMethod.getInstance());
        binding.tvVerdictSentences.setHighlightColor(Color.TRANSPARENT);
    }

    private void startVoiceCapture() {
        if (!SpeechRecognizer.isRecognitionAvailable(requireContext())) {
            Snackbar.make(binding.getRoot(), "Speech recognition not available on this device.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext());
        }
        isListening = true;
        binding.voiceWaveformView.setVisibility(View.VISIBLE);
        binding.voiceWaveformView.setListeningActive(true);
        binding.btnVoiceClaim.setText("Listening...");

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {
                if (binding != null) binding.voiceWaveformView.onRmsChanged(rmsdB);
            }
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {
                if (binding != null) binding.voiceWaveformView.setListeningActive(false);
            }
            @Override public void onError(int error) {
                stopVoiceCapture();
            }
            @Override public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty() && binding != null) {
                    binding.etClaimInput.setText(matches.get(0));
                }
                stopVoiceCapture();
            }
            @Override public void onPartialResults(Bundle partialResults) {
                ArrayList<String> matches = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty() && binding != null) {
                    binding.etClaimInput.setText(matches.get(0));
                }
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
    }

    private void stopVoiceCapture() {
        isListening = false;
        if (speechRecognizer != null) {
            try { speechRecognizer.stopListening(); } catch (Exception ignored) {}
        }
        if (binding != null) {
            binding.voiceWaveformView.setListeningActive(false);
            binding.voiceWaveformView.setVisibility(View.GONE);
            binding.btnVoiceClaim.setText("Voice Claim");
        }
    }

    private String extractFirstUrl(String text) {
        if (text == null || text.isEmpty()) return "";
        for (String token : text.split("\\s+")) {
            if (token.startsWith("http://") || token.startsWith("https://")) {
                return token;
            }
        }
        return "";
    }

    private void speakCurrentVerdict() {
        if (!ttsReady || latestResult == null) return;
        String speech = "Verity verdict: " + latestResult.getVerdict().getDisplayLabel()
                + ". Credibility score " + latestResult.getScore() + " out of 100. "
                + latestResult.getSummary();
        textToSpeech.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "verity_verdict");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
        }
        binding = null;
    }
}
