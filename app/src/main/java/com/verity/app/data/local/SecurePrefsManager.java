package com.verity.app.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import com.verity.app.BuildConfig;
import com.verity.app.util.HashUtils;

public class SecurePrefsManager {

    private static final String PREF_NAME = "verity_secure_prefs";
    private static final String KEY_GEMINI_API = "gemini_api_key";
    private static final String KEY_FACT_CHECK_API = "google_fact_check_key";
    private static final String KEY_ADMIN_PIN_HASH = "admin_pin_hash";
    private static final String KEY_ADMIN_ENGINE_LOCKED = "admin_engine_locked";
    private static final String KEY_CUSTOM_DOMAIN_RULES = "custom_domain_rules";

    private final SharedPreferences prefs;

    public SecurePrefsManager(Context context) {
        SharedPreferences created;
        try {
            MasterKey masterKey = new MasterKey.Builder(context.getApplicationContext())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            created = EncryptedSharedPreferences.create(
                    context.getApplicationContext(),
                    PREF_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            created = context.getApplicationContext().getSharedPreferences(PREF_NAME + "_fallback", Context.MODE_PRIVATE);
        }
        this.prefs = created;
    }

    public void setGeminiApiKey(String key) {
        prefs.edit().putString(KEY_GEMINI_API, key != null ? key.trim() : "").apply();
    }

    public String getGeminiApiKey() {
        String stored = prefs.getString(KEY_GEMINI_API, "");
        if (stored != null && !stored.trim().isEmpty()) {
            return stored.trim();
        }
        return BuildConfig.GEMINI_API_KEY != null ? BuildConfig.GEMINI_API_KEY.trim() : "";
    }

    public String getUserOverrideGeminiKey() {
        String stored = prefs.getString(KEY_GEMINI_API, "");
        return stored != null ? stored.trim() : "";
    }

    public void setFactCheckApiKey(String key) {
        prefs.edit().putString(KEY_FACT_CHECK_API, key != null ? key.trim() : "").apply();
    }

    public String getFactCheckApiKey() {
        String stored = prefs.getString(KEY_FACT_CHECK_API, "");
        if (stored != null && !stored.trim().isEmpty()) {
            return stored.trim();
        }
        return BuildConfig.GOOGLE_FACT_CHECK_KEY != null ? BuildConfig.GOOGLE_FACT_CHECK_KEY.trim() : "";
    }

    public String getUserOverrideFactCheckKey() {
        String stored = prefs.getString(KEY_FACT_CHECK_API, "");
        return stored != null ? stored.trim() : "";
    }

    public void clearAllKeys() {
        prefs.edit().clear().apply();
    }

    public boolean hasAdminPin() {
        String h = prefs.getString(KEY_ADMIN_PIN_HASH, "");
        return h != null && !h.isEmpty();
    }

    public void setAdminPin(String rawPin) {
        if (rawPin == null || rawPin.trim().length() < 4) return;
        String salted = HashUtils.sha256("verity_admin_salt_" + rawPin.trim());
        prefs.edit().putString(KEY_ADMIN_PIN_HASH, salted).apply();
    }

    public boolean verifyAdminPin(String rawPin) {
        if (rawPin == null) return false;
        String stored = prefs.getString(KEY_ADMIN_PIN_HASH, "");
        if (stored == null || stored.isEmpty()) return false;
        String candidate = HashUtils.sha256("verity_admin_salt_" + rawPin.trim());
        return stored.equals(candidate);
    }

    public boolean isAdminEngineLocked() {
        return prefs.getBoolean(KEY_ADMIN_ENGINE_LOCKED, false);
    }

    public void setAdminEngineLocked(boolean locked) {
        prefs.edit().putBoolean(KEY_ADMIN_ENGINE_LOCKED, locked).apply();
    }

    public String getCustomDomainRulesJson() {
        return prefs.getString(KEY_CUSTOM_DOMAIN_RULES, "{}");
    }

    public void setCustomDomainRulesJson(String json) {
        prefs.edit().putString(KEY_CUSTOM_DOMAIN_RULES, json != null ? json : "{}").apply();
    }
}
