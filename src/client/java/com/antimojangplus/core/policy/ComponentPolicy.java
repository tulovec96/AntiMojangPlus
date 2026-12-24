package com.antimojangplus.core.policy;

/**
 * Length and shape checks for chat components and translation keys (SEC-06, SEC-10).
 * These run before a component is rendered or resolved.
 */
public final class ComponentPolicy {
    private ComponentPolicy() {}

    public static boolean isTranslationKeyAllowed(String key) {
        if (key == null) return false;
        int len = key.length();
        if (len == 0 || len > PolicyLimits.MAX_TRANSLATION_KEY_LENGTH) return false;
        for (int i = 0; i < len; i++) {
            char c = key.charAt(i);
            if (c < 0x20 || c == 0x7f) return false;
        }
        return true;
    }

    public static boolean isFallbackAllowed(String fallback) {
        if (fallback == null) return true;
        if (fallback.length() > PolicyLimits.MAX_TRANSLATION_FALLBACK_LENGTH) return false;
        for (int i = 0; i < fallback.length(); i++) {
            char c = fallback.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') return false;
            if (c == 0x7f) return false;
        }
        return true;
    }

    public static boolean isArgCountAllowed(int argCount) {
        return argCount >= 0 && argCount <= PolicyLimits.MAX_TRANSLATION_ARGS;
    }

    public static boolean isComponentShapeAllowed(int depth, int nodes) {
        return depth >= 0 && depth <= PolicyLimits.MAX_COMPONENT_DEPTH
                && nodes >= 0 && nodes <= PolicyLimits.MAX_COMPONENT_NODES;
    }

    public static boolean isComponentStringAllowed(String value) {
        if (value == null) return true;
        if (value.length() > PolicyLimits.MAX_COMPONENT_STRING_LENGTH) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') return false;
            if (c == 0x7f) return false;
        }
        return true;
    }

    public static boolean isSuggestionAllowed(String value) {
        if (value == null) return true;
        if (value.length() > PolicyLimits.MAX_TRANSLATION_KEY_LENGTH) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 || c == 0x7f) return false;
        }
        return true;
    }
}
