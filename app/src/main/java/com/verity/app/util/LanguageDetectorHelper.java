package com.verity.app.util;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.languageid.LanguageIdentifier;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class LanguageDetectorHelper {

    private LanguageDetectorHelper() {}

    public static String detectLanguageTagSync(String text) {
        if (text == null || text.trim().length() < 8) return "";
        try {
            LanguageIdentifier client = LanguageIdentification.getClient();
            String code = Tasks.await(client.identifyLanguage(text), 4, TimeUnit.SECONDS);
            client.close();
            if (code == null || "und".equals(code)) return "";
            return code.toLowerCase(Locale.US);
        } catch (Exception e) {
            return "";
        }
    }

    public static String readableLanguageName(String code) {
        if (code == null || code.isEmpty()) return "";
        Locale loc = Locale.forLanguageTag(code);
        String name = loc.getDisplayLanguage(Locale.ENGLISH);
        return name != null && !name.isEmpty() ? name : code.toUpperCase(Locale.US);
    }
}
