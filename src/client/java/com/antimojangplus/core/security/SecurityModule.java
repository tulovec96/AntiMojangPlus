package com.antimojangplus.core.security;

/**
 * Central registry of the unified security modules. Every protection in the mod
 * maps to one of these modules; configuration and logging use the module name.
 */
public enum SecurityModule {
    // Exploit prevention
    TRANSLATION_KEY_PROTECTION(Category.EXPLOIT_PREVENTION, true),
    LOCAL_HTTP_REQUEST_BLOCK(Category.EXPLOIT_PREVENTION, true),
    PACK_CACHE_ISOLATION(Category.EXPLOIT_PREVENTION, true),
    SHADER_OVERRIDE_STRIP(Category.EXPLOIT_PREVENTION, true),
    SERVER_PACK_STRIP(Category.EXPLOIT_PREVENTION, false),
    METEOR_FIX(Category.EXPLOIT_PREVENTION, true),
    COMPONENT_LIMIT(Category.EXPLOIT_PREVENTION, true),

    // Identity / fingerprinting
    BRAND_SPOOFING(Category.RUNTIME_PROTECTION, false),
    CHANNEL_SPOOFING(Category.NETWORK_SECURITY, true),
    KNOWN_PACK_FILTERING(Category.NETWORK_SECURITY, true),

    // Network
    PACKET_RATE_LIMIT(Category.NETWORK_SECURITY, true),
    PACKET_SIZE_LIMIT(Category.NETWORK_SECURITY, true),
    CHANNEL_RATE_LIMIT(Category.NETWORK_SECURITY, true),
    CHANNEL_VALIDATION(Category.NETWORK_SECURITY, true),
    LOCAL_RULES(Category.ACCESS_CONTROL, true),

    // Privacy / runtime
    CHAT_SIGNING_CONTROL(Category.RUNTIME_PROTECTION, true),
    TELEMETRY_BLOCKING(Category.RUNTIME_PROTECTION, true),
    NAME_BAN_BYPASS(Category.RUNTIME_PROTECTION, true),
    ACCOUNT_SESSION_GUARD(Category.AUTHENTICATION_AUTHORIZATION, true),

    // Access control
    SERVER_DOMAIN_ALLOWLIST(Category.ACCESS_CONTROL, true);

    public enum Category {
        EXPLOIT_PREVENTION,
        NETWORK_SECURITY,
        AUTHENTICATION_AUTHORIZATION,
        RUNTIME_PROTECTION,
        ANTI_ABUSE,
        ACCESS_CONTROL
    }

    private final Category category;
    private final boolean defaultEnabled;

    SecurityModule(Category category, boolean defaultEnabled) {
        this.category = category;
        this.defaultEnabled = defaultEnabled;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isDefaultEnabled() {
        return defaultEnabled;
    }
}
