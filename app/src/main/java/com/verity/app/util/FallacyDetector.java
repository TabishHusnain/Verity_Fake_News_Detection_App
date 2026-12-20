package com.verity.app.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Detects common logical fallacies and propaganda framing techniques in claims.
 */
public final class FallacyDetector {

    public static class FallacyFinding {
        public final String name;
        public final String explanation;

        public FallacyFinding(String name, String explanation) {
            this.name = name;
            this.explanation = explanation;
        }
    }

    private FallacyDetector() {}

    public static List<FallacyFinding> analyze(String text) {
        List<FallacyFinding> findings = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return findings;
        String lower = text.toLowerCase(Locale.US);

        if (containsAny(lower, "urgent", "tonight", "midnight", "before deleted", "act now", "immediately")) {
            findings.add(new FallacyFinding(
                    "False Urgency",
                    "Pressures you to share or act immediately before checking independent sources."
            ));
        }
        if (containsAny(lower, "furious", "shocking", "panic", "terrifying", "destroy", "disaster", "freeze all")) {
            findings.add(new FallacyFinding(
                    "Appeal to Fear / Outrage",
                    "Uses high-arousal emotional words to override analytical thinking."
            ));
        }
        if (containsAny(lower, "100%", "always", "never", "cures all", "guaranteed", "every single")) {
            findings.add(new FallacyFinding(
                    "Absolutism / Miracle Claim",
                    "Absolute guarantees ('100%', 'cures all') rarely hold up against real-world data."
            ));
        }
        if (containsAny(lower, "they don't want you to know", "media refuses", "big pharma", "secretly", "hidden leak", "cover-up")) {
            findings.add(new FallacyFinding(
                    "Conspiracy Framing",
                    "Asserts a hidden plot to dismiss the absence of verifiable evidence."
            ));
        }
        if (containsAny(lower, "either", "only two choices", "pick a side", "or else")) {
            findings.add(new FallacyFinding(
                    "False Dichotomy",
                    "Presents only two extreme outcomes while ignoring nuanced alternatives."
            ));
        }
        if (containsAny(lower, "forward to", "share to 10", "send to everyone", "pass this on")) {
            findings.add(new FallacyFinding(
                    "Chain-Forward Pressure",
                    "Classic viral propagation hook designed to artificially amplify unverified claims."
            ));
        }
        if (containsAny(lower, "idiot", "traitor", "corrupt clowns", "sheep", "brainwashed")) {
            findings.add(new FallacyFinding(
                    "Ad Hominem",
                    "Attacks people or groups instead of addressing factual evidence."
            ));
        }
        return findings;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }
}
