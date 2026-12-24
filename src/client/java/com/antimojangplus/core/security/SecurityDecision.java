package com.antimojangplus.core.security;

/** Outcome of a centralized security decision. */
public enum SecurityDecision {
    /** Request is trusted; continue normal processing. */
    ALLOW,
    /** Log the event and continue (monitor-only mode). */
    LOG_ONLY,
    /** Reject/drop the request. Never destructive outside the request itself. */
    BLOCK
}
