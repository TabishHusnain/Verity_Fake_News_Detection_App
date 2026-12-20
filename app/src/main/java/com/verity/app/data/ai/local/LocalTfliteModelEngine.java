package com.verity.app.data.ai.local;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import com.verity.app.data.remote.DomainCredibilityRegistry;
import com.verity.app.domain.ai.EvidenceBundle;
import com.verity.app.domain.ai.VerificationEngine;
import com.verity.app.domain.model.CitedSentence;
import com.verity.app.domain.model.EvidenceItem;
import com.verity.app.domain.model.ImageForensicsReport;
import com.verity.app.domain.model.ReasoningStep;
import com.verity.app.domain.model.VerdictType;
import com.verity.app.domain.model.VerificationLens;
import com.verity.app.domain.model.VerificationRequest;
import com.verity.app.domain.model.VerificationResult;
import java.io.FileInputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.tensorflow.lite.Interpreter;

public class LocalTfliteModelEngine implements VerificationEngine {

    private static final String MODEL_ASSET = "verity_model.tflite";
    private static final String[] MANIPULATION_WORDS = new String[]{
            "shocking", "urgent", "secret", "exposed", "miracle", "furious", "share before deleted",
            "100% guaranteed", "free money", "forward to", "they don't want you to know", "hoax", "conspiracy"
    };

    @Override
    public String getEngineName() {
        return "Local TFLite Engine";
    }

    @Override
    public boolean isAvailable(Context context) {
        return true; // Always available via TFLite model or built-in Demo Weights fallback
    }

    private boolean hasBundledTfliteModel(Context context) {
        try {
            String[] assets = context.getAssets().list("");
            if (assets == null) return false;
            boolean hasModel = false;
            boolean hasVocab = false;
            for (String a : assets) {
                if (MODEL_ASSET.equals(a)) hasModel = true;
                if ("vocab.json".equals(a)) hasVocab = true;
            }
            return hasModel && hasVocab;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public VerificationResult verify(Context context, VerificationRequest request, EvidenceBundle evidence) throws Exception {
        String claim = request.getRawInput();
        boolean usingRealTflite = hasBundledTfliteModel(context);

        float probFalse;
        float probMisleading;
        float probVerified;
        String engineLabel;

        if (usingRealTflite) {
            float[] probs = runTfliteInference(context, claim);
            probFalse = probs[0];
            probMisleading = probs[1];
            probVerified = probs[2];
            engineLabel = "On-Device Custom TFLite Model";
        } else {
            float[] probs = runHeuristicNlpScorer(claim, request.getLens(), evidence);
            probFalse = probs[0];
            probMisleading = probs[1];
            probVerified = probs[2];
            engineLabel = "Local Model (Demo Weights — Ready for .tflite)";
        }

        float maxProb = Math.max(probFalse, Math.max(probMisleading, probVerified));
        int score = Math.round((probVerified * 92f) + (probMisleading * 46f) + (probFalse * 12f));
        int evidenceConfidence = computeEvidenceConfidence(maxProb, evidence);

        VerdictType verdict;
        if (evidence != null && DomainCredibilityRegistry.TIER_SATIRE.equals(evidence.getDomainCredibilityTier())) {
            verdict = VerdictType.SATIRE;
            score = 35;
        } else if (evidenceConfidence < 45 || maxProb < 0.55f) {
            verdict = VerdictType.INSUFFICIENT_EVIDENCE;
        } else if (probVerified >= probFalse && probVerified >= probMisleading) {
            verdict = VerdictType.VERIFIED;
        } else if (probFalse >= probMisleading) {
            verdict = VerdictType.FABRICATED;
        } else {
            verdict = VerdictType.MISLEADING;
        }

        return buildAdversarialResult(request, evidence, verdict, score, evidenceConfidence,
                probFalse, probMisleading, probVerified, engineLabel);
    }

    private float[] runTfliteInference(Context context, String claim) throws Exception {
        TokenizerHelper tokenizer = new TokenizerHelper(context);
        float[][] input = tokenizer.tokenizeAndPad(claim);
        float[][] output = new float[1][3];

        try (AssetFileDescriptor fd = context.getAssets().openFd(MODEL_ASSET);
             FileInputStream fis = new FileInputStream(fd.getFileDescriptor());
             FileChannel channel = fis.getChannel()) {
            MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_ONLY, fd.getStartOffset(), fd.getDeclaredLength());
            try (Interpreter interpreter = new Interpreter(buffer)) {
                interpreter.run(input, output);
            }
        }
        return output[0];
    }

    private float[] runHeuristicNlpScorer(String claim, VerificationLens lens, EvidenceBundle evidence) {
        String lower = claim.toLowerCase(Locale.US);
        float falseScore = 0.22f;
        float misleadScore = 0.34f;
        float verifiedScore = 0.30f;

        int manipHits = 0;
        for (String w : MANIPULATION_WORDS) {
            if (lower.contains(w)) manipHits++;
        }
        if (manipHits > 0) {
            falseScore += Math.min(0.45f, manipHits * 0.16f);
            verifiedScore -= 0.14f;
        }

        if (lens == VerificationLens.FINANCE_CRYPTO && (lower.contains("guaranteed") || lower.contains("double your"))) {
            falseScore += 0.32f;
        }
        if (lens == VerificationLens.HEALTH_MEDICAL && (lower.contains("cure") || lower.contains("miracle"))) {
            falseScore += 0.28f;
        }

        if (evidence != null) {
            String tier = evidence.getDomainCredibilityTier();
            if (DomainCredibilityRegistry.TIER_HIGH.equals(tier)) {
                verifiedScore += 0.32f;
            } else if (DomainCredibilityRegistry.TIER_LOW.equals(tier)) {
                falseScore += 0.30f;
            }
            if (evidence.getImageForensics() != null) {
                if (evidence.getImageForensics().isAiSignatureDetected()) misleadScore += 0.28f;
                if (evidence.getImageForensics().isMismatchWarning()) falseScore += 0.24f;
            }
            List<EvidenceItem> items = evidence.getEvidenceItems();
            if (items != null && !items.isEmpty()) {
                for (EvidenceItem item : items) {
                    String snip = (item.getSnippet() + " " + item.getTitle()).toLowerCase(Locale.US);
                    if (snip.contains("false") || snip.contains("pants on fire") || snip.contains("fake")) {
                        falseScore += 0.35f;
                    } else if (snip.contains("misleading") || snip.contains("missing context")) {
                        misleadScore += 0.30f;
                    } else if (DomainCredibilityRegistry.TIER_HIGH.equals(item.getTrustTier())) {
                        verifiedScore += 0.16f;
                    }
                }
            }
        }

        falseScore = Math.max(0.05f, falseScore);
        misleadScore = Math.max(0.05f, misleadScore);
        verifiedScore = Math.max(0.05f, verifiedScore);
        float sum = falseScore + misleadScore + verifiedScore;
        return new float[]{falseScore / sum, misleadScore / sum, verifiedScore / sum};
    }

    private int computeEvidenceConfidence(float maxProb, EvidenceBundle evidence) {
        int conf = Math.round(maxProb * 65f);
        if (evidence != null && evidence.getEvidenceItems() != null) {
            conf += Math.min(30, evidence.getEvidenceItems().size() * 10);
        }
        if (evidence != null && DomainCredibilityRegistry.TIER_HIGH.equals(evidence.getDomainCredibilityTier())) {
            conf += 12;
        }
        return Math.max(20, Math.min(98, conf));
    }

    private VerificationResult buildAdversarialResult(
            VerificationRequest request, EvidenceBundle evidence, VerdictType verdict,
            int score, int evidenceConfidence, float pFalse, float pMislead, float pVerified,
            String engineLabel) {

        VerificationResult res = new VerificationResult();
        res.setClaimText(request.getRawInput());
        res.setLensUsed(request.getLens());
        res.setEngineLabel(engineLabel);
        res.setScore(score);
        res.setEvidenceConfidence(evidenceConfidence);
        res.setVerdict(verdict);
        res.setTimestampMillis(System.currentTimeMillis());

        List<String> proArgs = new ArrayList<>();
        List<String> conArgs = new ArrayList<>();
        List<String> redFlags = new ArrayList<>();
        List<ReasoningStep> steps = new ArrayList<>();

        String firstSourceName = "On-Device NLP & Lens Analyzer";
        String firstSourceUrl = "";
        String firstParagraph = "Claim normalized under " + request.getLens().getDisplayName() + " authority rules.";
        String firstTrust = "NEUTRAL";

        if (evidence != null && evidence.getEvidenceItems() != null && !evidence.getEvidenceItems().isEmpty()) {
            EvidenceItem top = evidence.getEvidenceItems().get(0);
            firstSourceName = top.getSourceName();
            firstSourceUrl = top.getUrl();
            firstParagraph = top.getSnippet();
            firstTrust = top.getTrustTier();
            proArgs.add("External reference retrieved from " + top.getSourceName() + ": " + top.getTitle());
        } else {
            proArgs.add("No direct corroborating peer-reviewed or primary .gov record found in offline/local bundle.");
        }

        if (pFalse > 0.35f) {
            conArgs.add("Linguistic classifier flagged sensationalist or high-risk phrasing ("
                    + Math.round(pFalse * 100) + "% false-pattern weight).");
        } else {
            conArgs.add("Language tone remains mostly neutral, though independent corroboration is required.");
        }

        String lower = request.getRawInput().toLowerCase(Locale.US);
        for (String w : MANIPULATION_WORDS) {
            if (lower.contains(w)) redFlags.add("Manipulation trigger: \"" + w + "\"");
        }
        if (evidence != null && evidence.getImageForensics() != null) {
            ImageForensicsReport img = evidence.getImageForensics();
            if (img.isAiSignatureDetected()) {
                redFlags.add("AI metadata signature: " + img.getAiGeneratorHint());
                conArgs.add("EXIF metadata indicates synthetic AI image generation.");
            }
            if (img.isMismatchWarning()) {
                redFlags.add("Cheapfake warning: caption urgency contrasts with scene labels.");
            }
        }

        steps.add(new ReasoningStep(
                "Claim Extraction",
                "Parsed Claim & Active Lens (" + request.getLens().getDisplayName() + ")",
                "Evaluated normalized claim structure and applied " + request.getLens().getAuthorityRule(),
                request.getRawInput(),
                "Verity Local Parser",
                "",
                "HIGH",
                1
        ));

        steps.add(new ReasoningStep(
                "Pro-Agent Finding",
                "Supporting Evidence & Domain Authority",
                String.join(" ", proArgs),
                firstParagraph,
                firstSourceName,
                firstSourceUrl,
                firstTrust,
                2
        ));

        steps.add(new ReasoningStep(
                "Con-Agent Finding",
                "Counter-Signals & Manipulation Audit",
                String.join(" ", conArgs),
                redFlags.isEmpty() ? "No overt sensationalist keywords detected." : String.join(" | ", redFlags),
                "Adversarial Con Analyzer",
                "",
                "NEUTRAL",
                3
        ));

        steps.add(new ReasoningStep(
                "Judge Calibration",
                "Confidence-Calibrated Verdict (" + verdict.getDisplayLabel() + ")",
                String.format(Locale.US, "TFLite/NLP class probabilities — False: %d%%, Misleading: %d%%, Verified: %d%%.",
                        Math.round(pFalse * 100), Math.round(pMislead * 100), Math.round(pVerified * 100)),
                "Final evidence confidence calibrated to " + evidenceConfidence + "%.",
                engineLabel,
                "",
                "HIGH",
                4
        ));

        String s1 = "Claim evaluated under the " + request.getLens().getDisplayName() + " verification lens.";
        String s2 = proArgs.get(0);
        String s3 = conArgs.get(0);
        String s4 = "Calibrated verdict: " + verdict.getDisplayLabel() + " with " + evidenceConfidence + "% evidence confidence.";

        res.setSummary(s1 + " " + s2 + " " + s3 + " " + s4);
        res.setSentencesList(Arrays.asList(
                new CitedSentence(s1, 1),
                new CitedSentence(s2, 2),
                new CitedSentence(s3, 3),
                new CitedSentence(s4, 4)
        ));
        res.setReasoningStepsList(steps);
        res.setProArguments(proArgs);
        res.setConArguments(conArgs);
        res.setRedFlags(redFlags);
        if (evidence != null && evidence.getEvidenceItems() != null) {
            res.setEvidenceItems(evidence.getEvidenceItems());
        }
        return res;
    }
}
