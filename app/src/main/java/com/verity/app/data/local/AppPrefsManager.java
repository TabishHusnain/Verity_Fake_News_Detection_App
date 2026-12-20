package com.verity.app.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

public class AppPrefsManager {

    private static final String PREF_NAME = "verity_app_prefs";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_GUEST_MODE = "guest_mode";
    private static final String KEY_DISPLAY_NAME = "display_name";
    private static final String KEY_ENGINE_MODE = "engine_mode";
    private static final String KEY_NIGHT_MODE = "night_mode";
    private static final String KEY_AUTO_SAVE = "auto_save";
    private static final String KEY_AUTO_TTS = "auto_tts";
    private static final String KEY_BIOMETRIC_LOCK = "biometric_lock";
    private static final String KEY_CHAT_GUARDIAN_ACTIVE = "chat_guardian_active";
    private static final String KEY_TOTAL_SCANS = "total_scans";
    private static final String KEY_DYNAMIC_COLOR = "dynamic_color";
    private static final String KEY_WEEKLY_DIGEST = "weekly_digest";
    private static final String KEY_LAST_OWNER_UID = "last_owner_uid";

    public static final String ENGINE_CLOUD_GEMINI = "CLOUD_GEMINI";
    public static final String ENGINE_LOCAL_TFLITE = "LOCAL_TFLITE";

    private final SharedPreferences prefs;

    public AppPrefsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isOnboardingDone() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public boolean isGuestMode() {
        return prefs.getBoolean(KEY_GUEST_MODE, false);
    }

    public void setGuestMode(boolean guest) {
        prefs.edit().putBoolean(KEY_GUEST_MODE, guest).apply();
    }

    public String getDisplayName() {
        return prefs.getString(KEY_DISPLAY_NAME, "Verity Researcher");
    }

    public void setDisplayName(String name) {
        prefs.edit().putString(KEY_DISPLAY_NAME, name != null && !name.trim().isEmpty() ? name.trim() : "Verity Researcher").apply();
    }

    public String getEngineMode() {
        return prefs.getString(KEY_ENGINE_MODE, ENGINE_CLOUD_GEMINI);
    }

    public void setEngineMode(String mode) {
        prefs.edit().putString(KEY_ENGINE_MODE, mode).apply();
    }

    public int getNightMode() {
        return prefs.getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setNightMode(int mode) {
        prefs.edit().putInt(KEY_NIGHT_MODE, mode).apply();
    }

    public boolean isAutoSaveEnabled() {
        return prefs.getBoolean(KEY_AUTO_SAVE, true);
    }

    public void setAutoSaveEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SAVE, enabled).apply();
    }

    public boolean isAutoTtsEnabled() {
        return prefs.getBoolean(KEY_AUTO_TTS, false);
    }

    public void setAutoTtsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_TTS, enabled).apply();
    }

    public boolean isBiometricLockEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC_LOCK, false);
    }

    public void setBiometricLockEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply();
    }

    public boolean isChatGuardianActive() {
        return prefs.getBoolean(KEY_CHAT_GUARDIAN_ACTIVE, false);
    }

    public void setChatGuardianActive(boolean active) {
        prefs.edit().putBoolean(KEY_CHAT_GUARDIAN_ACTIVE, active).apply();
    }

    public int getTotalScans() {
        return prefs.getInt(KEY_TOTAL_SCANS, 0);
    }

    public void incrementTotalScans() {
        prefs.edit().putInt(KEY_TOTAL_SCANS, getTotalScans() + 1).apply();
    }

    public boolean isDynamicColorEnabled() {
        return prefs.getBoolean(KEY_DYNAMIC_COLOR, false);
    }

    public void setDynamicColorEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply();
    }

    public boolean isWeeklyDigestEnabled() {
        return prefs.getBoolean(KEY_WEEKLY_DIGEST, false);
    }

    public void setWeeklyDigestEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WEEKLY_DIGEST, enabled).apply();
    }

    public String getLastOwnerUid() {
        return prefs.getString(KEY_LAST_OWNER_UID, "");
    }

    public void setLastOwnerUid(String uid) {
        prefs.edit().putString(KEY_LAST_OWNER_UID, uid != null ? uid : "").apply();
    }

    public void resetUserSessionFlags() {
        prefs.edit()
                .putBoolean(KEY_GUEST_MODE, false)
                .putString(KEY_DISPLAY_NAME, "Verity User")
                .putBoolean(KEY_CHAT_GUARDIAN_ACTIVE, false)
                .putBoolean(KEY_BIOMETRIC_LOCK, false)
                .putInt(KEY_TOTAL_SCANS, 0)
                .putString(KEY_LAST_OWNER_UID, "")
                .apply();
    }
}
