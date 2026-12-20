package com.verity.app.domain.model;

public class EvidenceItem {
    private String sourceName;
    private String domain;
    private String title;
    private String snippet;
    private String url;
    private String trustTier;
    private String publishedDate;

    public EvidenceItem() {}

    public EvidenceItem(String sourceName, String domain, String title, String snippet,
                        String url, String trustTier, String publishedDate) {
        this.sourceName = sourceName;
        this.domain = domain;
        this.title = title;
        this.snippet = snippet;
        this.url = url;
        this.trustTier = trustTier;
        this.publishedDate = publishedDate;
    }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getDomain() { return domain; }
    public void setDomain(String domain) { this.domain = domain; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSnippet() { return snippet; }
    public void setSnippet(String snippet) { this.snippet = snippet; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getTrustTier() { return trustTier; }
    public void setTrustTier(String trustTier) { this.trustTier = trustTier; }
    public String getPublishedDate() { return publishedDate; }
    public void setPublishedDate(String publishedDate) { this.publishedDate = publishedDate; }
}
