package com.verity.app.domain.model;

import androidx.annotation.ColorRes;
import com.verity.app.R;

public enum VerdictType {
    VERIFIED("Verified", R.color.verdict_verified, R.color.verdict_verified_bg),
    MISLEADING("Misleading / Unverified", R.color.verdict_misleading, R.color.verdict_misleading_bg),
    FABRICATED("Fabricated / False", R.color.verdict_false, R.color.verdict_false_bg),
    INSUFFICIENT_EVIDENCE("Insufficient Evidence", R.color.verdict_insufficient, R.color.verdict_insufficient_bg),
    SATIRE("Satire / Parody", R.color.verdict_satire, R.color.verdict_satire_bg);

    private final String displayLabel;
    private final int colorRes;
    private final int bgColorRes;

    VerdictType(String displayLabel, @ColorRes int colorRes, @ColorRes int bgColorRes) {
        this.displayLabel = displayLabel;
        this.colorRes = colorRes;
        this.bgColorRes = bgColorRes;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    @ColorRes
    public int getColorRes() {
        return colorRes;
    }

    @ColorRes
    public int getBgColorRes() {
        return bgColorRes;
    }

    public static VerdictType fromString(String value) {
        if (value == null) return INSUFFICIENT_EVIDENCE;
        String upper = value.trim().toUpperCase();
        if (upper.contains("SATIRE") || upper.contains("PARODY")) return SATIRE;
        if (upper.contains("VERIFIED") || upper.contains("TRUE")) return VERIFIED;
        if (upper.contains("FABRICATED") || upper.contains("FALSE") || upper.contains("FAKE")) return FABRICATED;
        if (upper.contains("MISLEADING") || upper.contains("UNVERIFIED") || upper.contains("MIXED")) return MISLEADING;
        return INSUFFICIENT_EVIDENCE;
    }
}
