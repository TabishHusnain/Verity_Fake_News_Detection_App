package com.verity.app.domain.model;

public class PreBunkQuestion {
    private String id;
    private String realHeadline;
    private String fakeHeadline;
    private String technique;
    private String explanation;

    public PreBunkQuestion() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRealHeadline() { return realHeadline; }
    public void setRealHeadline(String realHeadline) { this.realHeadline = realHeadline; }
    public String getFakeHeadline() { return fakeHeadline; }
    public void setFakeHeadline(String fakeHeadline) { this.fakeHeadline = fakeHeadline; }
    public String getTechnique() { return technique; }
    public void setTechnique(String technique) { this.technique = technique; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
