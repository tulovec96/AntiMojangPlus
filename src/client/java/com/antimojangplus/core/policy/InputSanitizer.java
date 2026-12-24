package com.antimojangplus.core.policy;

/** Small pure string helpers shared by the log pipeline. */
public final class InputSanitizer {
    private InputSanitizer() {}

    public static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (maxLength <= 0) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength) + "...(" + value.length() + " chars)";
    }

    public static boolean isSafeDisplayString(String value, int maxLength) {
        if (value == null || value.length() > maxLength) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') return false;
            if (c == 0x7f) return false;
        }
        return true;
    }
}
