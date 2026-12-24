package com.antimojangplus.permissions;

/**
 * Central authorization logic for mod whitelisting and administrative actions.
 * Decisions are local and never accept permission data from server packets.
 * Default deny: anything not explicitly allowed is blocked.
 */
public final class PermissionService {

    public enum Mode {
        BLOCK_ALL,
        AUTO,
        CUSTOM
    }

    private PermissionService() {}

    /**
     * Decide whether a mod's content may pass through protection.
     *
     * @param mode             current whitelist mode
     * @param hasChannels      mod registers network channels (AUTO criterion)
     * @param customListed     mod was selected by the local user (CUSTOM)
     * @param inDependencyClosure required dependency of a whitelisted mod
     */
    public static boolean isModAllowed(Mode mode, boolean hasChannels, boolean customListed, boolean inDependencyClosure) {
        if (mode == null) return false;
        if (inDependencyClosure) return true;
        return switch (mode) {
            case BLOCK_ALL -> false;
            case AUTO -> hasChannels;
            case CUSTOM -> customListed;
        };
    }

    public static boolean isModAllowed(String modeName, boolean hasChannels, boolean customListed, boolean inDependencyClosure) {
        if (modeName == null) return false;
        try {
            return isModAllowed(Mode.valueOf(modeName), hasChannels, customListed, inDependencyClosure);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Administrative commands require an explicit local opt-in in config. */
    public static boolean canUseAdminCommand(boolean debugCommandEnabled) {
        return debugCommandEnabled;
    }

    /**
     * Sensitive local actions (account import/export, config reset) require explicit
     * local user confirmation and are never authorized by network-supplied data.
     */
    public static boolean canPerformLocalAdminAction(boolean explicitUserConfirmation) {
        return explicitUserConfirmation;
    }
}
