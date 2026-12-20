package com.verity.app.data.ai;

import android.content.Context;
import com.verity.app.data.local.AppPrefsManager;
import com.verity.app.domain.ai.VerificationEngine;

/**
 * Loads Cloud or Local VerificationEngine implementations via reflection so either
 * com.verity.app.data.ai.cloud or com.verity.app.data.ai.local can be deleted cleanly
 * without breaking compilation of any other file.
 */
public final class VerificationEngineFactory {

    private static final String CLOUD_CLASS = "com.verity.app.data.ai.cloud.CloudGeminiAgentEngine";
    private static final String LOCAL_CLASS = "com.verity.app.data.ai.local.LocalTfliteModelEngine";

    private VerificationEngineFactory() {}

    public static boolean isCloudImplementationPresent() {
        return classExists(CLOUD_CLASS);
    }

    public static boolean isLocalImplementationPresent() {
        return classExists(LOCAL_CLASS);
    }

    public static VerificationEngine getActiveEngine(Context context) {
        String mode = new AppPrefsManager(context).getEngineMode();
        if (AppPrefsManager.ENGINE_CLOUD_GEMINI.equals(mode)) {
            VerificationEngine cloud = instantiate(CLOUD_CLASS);
            if (cloud != null) return cloud;
        }
        VerificationEngine local = instantiate(LOCAL_CLASS);
        if (local != null) return local;
        VerificationEngine cloudFallback = instantiate(CLOUD_CLASS);
        if (cloudFallback != null) return cloudFallback;
        throw new IllegalStateException("No VerificationEngine implementation found.");
    }

    private static boolean classExists(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static VerificationEngine instantiate(String className) {
        try {
            Class<?> clazz = Class.forName(className);
            Object instance = clazz.getDeclaredConstructor().newInstance();
            return (VerificationEngine) instance;
        } catch (Throwable t) {
            return null;
        }
    }
}
