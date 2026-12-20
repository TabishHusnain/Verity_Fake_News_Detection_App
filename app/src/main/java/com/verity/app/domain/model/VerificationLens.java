package com.verity.app.domain.model;

public enum VerificationLens {
    GENERAL("General", "Broad news, social claims, and viral media"),
    HEALTH_MEDICAL("Health & Medical", "Enforces WHO, CDC, NIH, and Europe PMC peer-reviewed evidence"),
    FINANCE_CRYPTO("Finance & Crypto", "Enforces regulatory .gov records and flags guaranteed-return scams"),
    ELECTIONS_POLICY("Elections & Policy", "Enforces official legislative records and flags voter misinformation");

    private final String displayName;
    private final String authorityRule;

    VerificationLens(String displayName, String authorityRule) {
        this.displayName = displayName;
        this.authorityRule = authorityRule;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAuthorityRule() {
        return authorityRule;
    }

    public static VerificationLens fromName(String name) {
        if (name == null) return GENERAL;
        for (VerificationLens lens : values()) {
            if (lens.name().equalsIgnoreCase(name) || lens.displayName.equalsIgnoreCase(name)) {
                return lens;
            }
        }
        return GENERAL;
    }
}
