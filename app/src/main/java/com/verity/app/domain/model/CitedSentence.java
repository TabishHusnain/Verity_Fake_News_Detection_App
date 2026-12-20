package com.verity.app.domain.model;

public class CitedSentence {
    private String sentenceText;
    private int citationIndex;

    public CitedSentence() {}

    public CitedSentence(String sentenceText, int citationIndex) {
        this.sentenceText = sentenceText;
        this.citationIndex = citationIndex;
    }

    public String getSentenceText() { return sentenceText; }
    public void setSentenceText(String sentenceText) { this.sentenceText = sentenceText; }
    public int getCitationIndex() { return citationIndex; }
    public void setCitationIndex(int citationIndex) { this.citationIndex = citationIndex; }
}
