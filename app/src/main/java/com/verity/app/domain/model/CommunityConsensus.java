package com.verity.app.domain.model;

public class CommunityConsensus {
    public long totalChecks = 0L;
    public long verifiedCount = 0L;
    public long misleadingCount = 0L;
    public long falseCount = 0L;

    public boolean hasData() {
        return totalChecks > 0;
    }
}
