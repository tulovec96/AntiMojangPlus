package com.antimojangplus.core.policy;

/**
 * Explicit, documented limits for every untrusted-input boundary.
 * All values are local constants; none are read from server input.
 */
public final class PolicyLimits {
    private PolicyLimits() {}

    // Packet size and content limits (SEC-01)
    public static final int MIN_PACKET_BYTES = 65_536;
    public static final int MAX_PACKET_BYTES = 8_388_608;
    public static final int DEFAULT_MAX_PACKET_BYTES = 2_097_152;
    public static final int MAX_PACKET_NAME_LENGTH = 256;

    // Chat component and translation limits (SEC-06, SEC-10)
    public static final int MAX_COMPONENT_DEPTH = 64;
    public static final int MAX_COMPONENT_NODES = 2_048;
    public static final int MAX_TRANSLATION_KEY_LENGTH = 256;
    public static final int MAX_TRANSLATION_FALLBACK_LENGTH = 4_096;
    public static final int MAX_TRANSLATION_ARGS = 64;
    public static final int MAX_COMPONENT_STRING_LENGTH = 32_767;

    // Rate limit bounds (NET-01..NET-03, NET-06)
    public static final int MIN_PACKETS_PER_SECOND = 100;
    public static final int MAX_PACKETS_PER_SECOND = 1_000_000;
    public static final int DEFAULT_PACKETS_PER_SECOND = 10_000;
    public static final int MIN_BURST_SIZE = 100;
    public static final int MAX_BURST_SIZE = 1_000_000;
    public static final int DEFAULT_BURST_SIZE = 10_000;
    public static final int MIN_PACKETS_PER_CHANNEL = 10;
    public static final int MAX_PACKETS_PER_CHANNEL = 100_000;
    public static final int DEFAULT_PACKETS_PER_CHANNEL = 2_000;
    public static final int ADAPTIVE_DROP_THRESHOLD_PER_SECOND = 50;
    public static final long ADAPTIVE_QUIET_RESET_MS = 60_000L;
    public static final int MAX_IDENTIFIER_LENGTH = 512;
    public static final int MAX_HOSTNAME_LENGTH = 253;

    // Cache and collection bounds (PERF-03, SEC-13, UI-05)
    public static final int MAX_DNS_CACHE_ENTRIES = 256;
    public static final long DNS_CACHE_TTL_MS = 30_000L;
    public static final int MAX_AUDIT_ENTRIES = 512;
    public static final int LOG_LINE_MAX_LENGTH = 1_024;
    public static final int MAX_DIAGNOSTIC_LOG_LINES = 100;

    // Config limits (CFG-01, CFG-06, CFG-07, SEC-07, SEC-14)
    public static final int CONFIG_SCHEMA_VERSION = 2;
    public static final int MAX_CONFIG_BYTES = 65_536;
    public static final int MAX_BACKUPS = 3;
    public static final long MAX_BACKUP_BYTES = 262_144L;
    public static final int MAX_PROFILES = 64;
    public static final int MAX_PROFILE_NAME_LENGTH = 64;
    public static final int MAX_RULES = 512;
    public static final int MAX_URL_LENGTH = 2_048;

    // Log rotation defaults (UI-05)
    public static final long LOG_FILE_MAX_BYTES = 524_288L;
    public static final int LOG_FILE_KEEP = 3;
}
