package com.verity.app.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class HashUtils {

    private HashUtils() {}

    public static String sha256(String input) {
        if (input == null) input = "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                String h = Integer.toHexString(0xff & b);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }

    public static String claimCacheKey(String normalizedInput, String lensName) {
        String safeInput = normalizedInput != null ? normalizedInput.trim().toLowerCase() : "";
        String safeLens = lensName != null ? lensName.trim().toUpperCase() : "GENERAL";
        return sha256(safeInput + "|" + safeLens);
    }
}
