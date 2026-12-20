package com.verity.app.domain.model;

import java.util.ArrayList;
import java.util.List;

public class CibAnalysisResult {
    private String queryText = "";
    private int coordinatedScore = 0;
    private int gdeltArticleCount = 0;
    private int gdeltUniqueDomains = 0;
    private int hnHitCount = 0;
    private List<String> chainForwardMatches = new ArrayList<>();
    private List<String> signals = new ArrayList<>();
    private String summary = "";

    public String getQueryText() { return queryText; }
    public void setQueryText(String queryText) { this.queryText = queryText; }
    public int getCoordinatedScore() { return coordinatedScore; }
    public void setCoordinatedScore(int coordinatedScore) { this.coordinatedScore = Math.max(0, Math.min(100, coordinatedScore)); }
    public int getGdeltArticleCount() { return gdeltArticleCount; }
    public void setGdeltArticleCount(int gdeltArticleCount) { this.gdeltArticleCount = gdeltArticleCount; }
    public int getGdeltUniqueDomains() { return gdeltUniqueDomains; }
    public void setGdeltUniqueDomains(int gdeltUniqueDomains) { this.gdeltUniqueDomains = gdeltUniqueDomains; }
    public int getHnHitCount() { return hnHitCount; }
    public void setHnHitCount(int hnHitCount) { this.hnHitCount = hnHitCount; }
    public List<String> getChainForwardMatches() { return chainForwardMatches; }
    public void setChainForwardMatches(List<String> chainForwardMatches) { this.chainForwardMatches = chainForwardMatches; }
    public List<String> getSignals() { return signals; }
    public void setSignals(List<String> signals) { this.signals = signals; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
}
