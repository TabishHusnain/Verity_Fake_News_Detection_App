package com.verity.app.domain.model;

import java.util.ArrayList;
import java.util.List;

public class VerificationResult {
    private String claimHash = "";
    private String claimText = "";
    private int score = 50;
    private int evidenceConfidence = 0;
    private VerdictType verdict = VerdictType.INSUFFICIENT_EVIDENCE;
    private String summary = "";
    private List<CitedSentence> sentencesList = new ArrayList<>();
    private List<ReasoningStep> reasoningStepsList = new ArrayList<>();
    private List<String> proArguments = new ArrayList<>();
    private List<String> conArguments = new ArrayList<>();
    private List<String> redFlags = new ArrayList<>();
    private VerificationLens lensUsed = VerificationLens.GENERAL;
    private String engineLabel = "";
    private boolean fromCache = false;
    private long timestampMillis = System.currentTimeMillis();
    private List<EvidenceItem> evidenceItems = new ArrayList<>();
    private CommunityConsensus communityConsensus;
    private String detectedLanguage = "";

    public String getClaimHash() { return claimHash; }
    public void setClaimHash(String claimHash) { this.claimHash = claimHash; }
    public String getClaimText() { return claimText; }
    public void setClaimText(String claimText) { this.claimText = claimText; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = Math.max(0, Math.min(100, score)); }
    public int getEvidenceConfidence() { return evidenceConfidence; }
    public void setEvidenceConfidence(int evidenceConfidence) {
        this.evidenceConfidence = Math.max(0, Math.min(100, evidenceConfidence));
    }
    public VerdictType getVerdict() { return verdict; }
    public void setVerdict(VerdictType verdict) { this.verdict = verdict; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public List<CitedSentence> getSentencesList() { return sentencesList; }
    public void setSentencesList(List<CitedSentence> sentencesList) { this.sentencesList = sentencesList; }
    public List<ReasoningStep> getReasoningStepsList() { return reasoningStepsList; }
    public void setReasoningStepsList(List<ReasoningStep> reasoningStepsList) { this.reasoningStepsList = reasoningStepsList; }
    public List<String> getProArguments() { return proArguments; }
    public void setProArguments(List<String> proArguments) { this.proArguments = proArguments; }
    public List<String> getConArguments() { return conArguments; }
    public void setConArguments(List<String> conArguments) { this.conArguments = conArguments; }
    public List<String> getRedFlags() { return redFlags; }
    public void setRedFlags(List<String> redFlags) { this.redFlags = redFlags; }
    public VerificationLens getLensUsed() { return lensUsed; }
    public void setLensUsed(VerificationLens lensUsed) { this.lensUsed = lensUsed; }
    public String getEngineLabel() { return engineLabel; }
    public void setEngineLabel(String engineLabel) { this.engineLabel = engineLabel; }
    public boolean isFromCache() { return fromCache; }
    public void setFromCache(boolean fromCache) { this.fromCache = fromCache; }
    public long getTimestampMillis() { return timestampMillis; }
    public void setTimestampMillis(long timestampMillis) { this.timestampMillis = timestampMillis; }
    public List<EvidenceItem> getEvidenceItems() { return evidenceItems; }
    public void setEvidenceItems(List<EvidenceItem> evidenceItems) { this.evidenceItems = evidenceItems; }
    public CommunityConsensus getCommunityConsensus() { return communityConsensus; }
    public void setCommunityConsensus(CommunityConsensus communityConsensus) { this.communityConsensus = communityConsensus; }
    public String getDetectedLanguage() { return detectedLanguage; }
    public void setDetectedLanguage(String detectedLanguage) { this.detectedLanguage = detectedLanguage; }
}
