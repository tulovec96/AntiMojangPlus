package com.antimojangplus.utilities.lang;

/**
 * String keys for AntiMojangPlus UI text. Values are intentionally namespaced like vanilla
 * translation keys but live in a private lookup table (see {@link SecurityLang}) that
 * bypasses the vanilla {@code Language} map. Server resource packs cannot override
 * these strings because they are never exposed to the vanilla resource manager.
 */
public final class SecurityStrings {
    private SecurityStrings() {}

    public static final String CONFIG_TITLE = "antimojangplus.config.title";

    public static final String TAB_PROTECTION = "antimojangplus.tab.protection";
    public static final String TAB_ACCOUNTS = "antimojangplus.tab.accounts";
    public static final String TAB_WHITELIST = "antimojangplus.tab.whitelist";
    public static final String TAB_MISC = "antimojangplus.tab.misc";

    // Settings-menu section headers (values carry their own §-formatting).
    public static final String SECTION_CLIENT_BRAND = "antimojangplus.section.clientBrand";
    public static final String SECTION_RESOURCE_PACK = "antimojangplus.section.resourcePack";
    public static final String SECTION_KEY_RESOLUTION = "antimojangplus.section.keyResolution";
    public static final String SECTION_PRIVACY = "antimojangplus.section.privacy";
    public static final String SECTION_ALERTS = "antimojangplus.section.alerts";
    public static final String SECTION_ACCOUNTS = "antimojangplus.section.accounts";
    public static final String SECTION_SAVED_ACCOUNTS = "antimojangplus.section.savedAccounts";
    public static final String SECTION_ADD_ACCOUNT = "antimojangplus.section.addAccount";
    public static final String SECTION_MOD_WHITELIST = "antimojangplus.section.modWhitelist";
    public static final String SECTION_INSTALLED_MODS = "antimojangplus.section.installedMods";
    public static final String SECTION_RESTART_WARNING = "antimojangplus.section.restartWarning";
    public static final String SECTION_DEBUG = "antimojangplus.section.debug";
    public static final String ACCOUNT_CURRENT = "antimojangplus.account.current";
    public static final String WHITELIST_SUFFIX_CHANNELS = "antimojangplus.whitelist.suffix.channels";

    public static final String OPTION_SPOOF_AS_VANILLA = "antimojangplus.option.spoofAsVanilla";
    public static final String OPTION_SPOOF_AS_VANILLA_TOOLTIP = "antimojangplus.option.spoofAsVanilla.tooltip";

    public static final String OPTION_WHITELIST_MODE = "antimojangplus.option.whitelistMode";
    public static final String OPTION_WHITELIST_MODE_LOCKED_TOOLTIP = "antimojangplus.option.whitelistMode.locked.tooltip";
    public static final String WHITELIST_SEARCH = "antimojangplus.whitelist.search";

    public static final String WHITELIST_MODE_BLOCK_ALL = "antimojangplus.whitelist.mode.blockAll";
    public static final String WHITELIST_MODE_AUTO = "antimojangplus.whitelist.mode.auto";
    public static final String WHITELIST_MODE_CUSTOM = "antimojangplus.whitelist.mode.custom";
    public static final String WHITELIST_MODE_BLOCK_ALL_TOOLTIP = "antimojangplus.whitelist.mode.blockAll.tooltip";
    public static final String WHITELIST_MODE_AUTO_TOOLTIP = "antimojangplus.whitelist.mode.auto.tooltip";
    public static final String WHITELIST_MODE_CUSTOM_TOOLTIP = "antimojangplus.whitelist.mode.custom.tooltip";

    public static final String EP_MANAGED_HEADER = "antimojangplus.ep.managed.header";
    public static final String EP_MANAGED_TOOLTIP = "antimojangplus.ep.managed.tooltip";

    // Generic "managed by another mod" strings; %s is the managing mod's display name.
    public static final String COMPAT_MANAGED_HEADER = "antimojangplus.compat.managed.header";
    public static final String COMPAT_MANAGED_TOOLTIP = "antimojangplus.compat.managed.tooltip";

    public static final String OPTION_ISOLATE_PACK_CACHE = "antimojangplus.option.isolatePackCache";
    public static final String OPTION_BLOCK_LOCAL_PACK_URLS = "antimojangplus.option.blockLocalPackUrls";
    public static final String OPTION_STRIP_MOD_SHADERS = "antimojangplus.option.stripModShaders";
    public static final String OPTION_CLEAR_CACHE = "antimojangplus.option.clearCache";
    public static final String OPTION_KEY_RESOLUTION_SPOOFING = "antimojangplus.option.keyResolutionSpoofing";
    public static final String OPTION_FAKE_DEFAULT_KEYBINDS = "antimojangplus.option.fakeDefaultKeybinds";
    public static final String OPTION_METEOR_FIX = "antimojangplus.option.meteorFix";
    public static final String OPTION_PACK_STRIP_MODE = "antimojangplus.option.packStripMode";

    public static final String PACKSTRIP_MODE_MANUAL = "antimojangplus.packstrip.mode.manual";
    public static final String PACKSTRIP_MODE_ASK = "antimojangplus.packstrip.mode.ask";
    public static final String PACKSTRIP_MODE_ALWAYS_ON = "antimojangplus.packstrip.mode.alwaysOn";
    public static final String PACKSTRIP_MODE_MANUAL_TOOLTIP = "antimojangplus.packstrip.mode.manual.tooltip";
    public static final String PACKSTRIP_MODE_ASK_TOOLTIP = "antimojangplus.packstrip.mode.ask.tooltip";
    public static final String PACKSTRIP_MODE_ALWAYS_ON_TOOLTIP = "antimojangplus.packstrip.mode.alwaysOn.tooltip";

    public static final String PACKSTRIP_TITLE = "antimojangplus.packstrip.title";
    public static final String PACKSTRIP_REQUIRED = "antimojangplus.packstrip.required";
    public static final String PACKSTRIP_OPTIONAL = "antimojangplus.packstrip.optional";
    public static final String PACKSTRIP_STRIPPED = "antimojangplus.packstrip.stripped";
    public static final String PACKSTRIP_CONTINUE = "antimojangplus.packstrip.continue";
    public static final String PACKSTRIP_LOAD_REAL = "antimojangplus.packstrip.loadReal";

    public static final String OPTION_CHAT_SIGNING = "antimojangplus.option.chatSigning";
    public static final String OPTION_DISABLE_TELEMETRY = "antimojangplus.option.disableTelemetry";

    public static final String OPTION_SHOW_ALERTS = "antimojangplus.option.showAlerts";
    public static final String OPTION_SHOW_TOASTS = "antimojangplus.option.showToasts";
    public static final String OPTION_LOG_DETECTIONS = "antimojangplus.option.logDetections";
    public static final String OPTION_DEBUG_ALERTS = "antimojangplus.option.debugAlerts";
    public static final String OPTION_DEBUG_COMMAND = "antimojangplus.option.debugCommand";
    public static final String OPTION_HIDE_INSECURE_INDICATORS = "antimojangplus.option.hideInsecureIndicators";
    public static final String OPTION_HIDE_MODIFIED_INDICATORS = "antimojangplus.option.hideModifiedIndicators";
    public static final String OPTION_HIDE_SYSTEM_MSG_INDICATORS = "antimojangplus.option.hideSystemMsgIndicators";
    public static final String OPTION_HIDE_WARNING_TOAST = "antimojangplus.option.hideWarningToast";

    public static final String BRAND_VANILLA = "antimojangplus.brand.vanilla";
    public static final String BRAND_FABRIC = "antimojangplus.brand.fabric";

    public static final String TRANSLATION_MODE_SPOOF = "antimojangplus.translationMode.spoof";
    public static final String TRANSLATION_MODE_BLOCK = "antimojangplus.translationMode.block";

    public static final String ACCOUNT_ADD_SESSION = "antimojangplus.account.addSession";
    public static final String ACCOUNT_ADD_SESSION_TOOLTIP = "antimojangplus.account.addSession.tooltip";
    public static final String ACCOUNT_ADD_OFFLINE = "antimojangplus.account.addOffline";
    public static final String ACCOUNT_ADD_OFFLINE_TOOLTIP = "antimojangplus.account.addOffline.tooltip";

    public static final String UPDATE_TITLE = "antimojangplus.update.title";
    public static final String UPDATE_MESSAGE = "antimojangplus.update.message";
    public static final String UPDATE_CURRENT = "antimojangplus.update.current";
    public static final String UPDATE_LATEST = "antimojangplus.update.latest";
    public static final String UPDATE_DOWNLOAD = "antimojangplus.update.download";
    public static final String UPDATE_SKIP = "antimojangplus.update.skip";
    public static final String UPDATE_CANCEL = "antimojangplus.update.cancel";

    public static final String TAMPER_TITLE = "antimojangplus.tamper.title";
    public static final String TAMPER_WARNING = "antimojangplus.tamper.warning";
    public static final String TAMPER_MISMATCH = "antimojangplus.tamper.mismatch";
    public static final String TAMPER_MALICIOUS = "antimojangplus.tamper.malicious";
    public static final String TAMPER_COMPROMISED = "antimojangplus.tamper.compromised";
    public static final String TAMPER_ACTION = "antimojangplus.tamper.action";
    public static final String TAMPER_EXPECTED = "antimojangplus.tamper.expected";
    public static final String TAMPER_ACTUAL = "antimojangplus.tamper.actual";
    public static final String TAMPER_DOWNLOAD = "antimojangplus.tamper.download";
    public static final String TAMPER_DISMISS_PERMANENT = "antimojangplus.tamper.dismiss_permanent";

    // Chat alerts + toast titles (user-visible runtime messages)
    public static final String ALERT_TRACKPACK_PATTERN = "antimojangplus.alert.trackpack.pattern";
    public static final String TOAST_TRACKPACK = "antimojangplus.toast.trackpack";
    public static final String ALERT_SHADER_STRIP = "antimojangplus.alert.shaderStrip";
    public static final String ALERT_SHADER_STRIP_MULTI = "antimojangplus.alert.shaderStrip.multi";
    public static final String TOAST_SHADER_STRIP = "antimojangplus.toast.shaderStrip";
    public static final String ALERT_PORTSCAN_BLOCKED = "antimojangplus.alert.portscan.blocked";
    public static final String ALERT_PORTSCAN_DETECTED = "antimojangplus.alert.portscan.detected";
    public static final String TOAST_PORTSCAN = "antimojangplus.toast.portscan";
    public static final String ALERT_PORTSCAN_SUMMARY_SINGLE = "antimojangplus.alert.portscan.summary.single";
    public static final String ALERT_PORTSCAN_SUMMARY_MULTI = "antimojangplus.alert.portscan.summary.multi";
    public static final String ALERT_PORTSCAN_SUMMARY_MORE = "antimojangplus.alert.portscan.summary.more";

    // Key-resolution probe alert + toast + one-time hint
    public static final String ALERT_KEYRESOLUTION = "antimojangplus.alert.keyresolution";
    public static final String TOAST_KEYRESOLUTION = "antimojangplus.toast.keyresolution";
    public static final String HINT_ALERTS_CAN_BE_DISABLED = "antimojangplus.hint.alertsCanBeDisabled";

    // /antimojangplus command output
    public static final String COMMAND_HELP_HEADER = "antimojangplus.command.help.header";
    public static final String COMMAND_HELP_INFO = "antimojangplus.command.help.info";
    public static final String COMMAND_HELP_CHANNELS = "antimojangplus.command.help.channels";

    public static final String COMMAND_OVERVIEW_HEADER = "antimojangplus.command.overview.header";
    public static final String COMMAND_OVERVIEW_TOTAL_MODS = "antimojangplus.command.overview.totalMods";
    public static final String COMMAND_OVERVIEW_VANILLA_KEYS = "antimojangplus.command.overview.vanillaKeys";
    public static final String COMMAND_OVERVIEW_SERVER_KEYS = "antimojangplus.command.overview.serverKeys";
    public static final String COMMAND_OVERVIEW_TOTAL_KEYS = "antimojangplus.command.overview.totalKeys";
    public static final String COMMAND_OVERVIEW_TOTAL_KEYBINDS = "antimojangplus.command.overview.totalKeybinds";
    public static final String COMMAND_OVERVIEW_TOTAL_SHADERS = "antimojangplus.command.overview.totalShaders";
    public static final String COMMAND_OVERVIEW_TOTAL_KNOWN_PACKS = "antimojangplus.command.overview.totalKnownPacks";
    public static final String COMMAND_OVERVIEW_MODS_HEADER = "antimojangplus.command.overview.modsHeader";
    public static final String COMMAND_OVERVIEW_NO_MODS = "antimojangplus.command.overview.noMods";
    public static final String COMMAND_OVERVIEW_USE_INFO = "antimojangplus.command.overview.useInfo";

    public static final String COMMAND_INFO_NOT_FOUND = "antimojangplus.command.info.notFound";
    public static final String COMMAND_INFO_USE_LIST = "antimojangplus.command.info.useList";
    public static final String COMMAND_INFO_HEADER = "antimojangplus.command.info.header";
    public static final String COMMAND_INFO_ID = "antimojangplus.command.info.id";
    public static final String COMMAND_INFO_TRANSLATION_KEYS = "antimojangplus.command.info.translationKeys";
    public static final String COMMAND_INFO_NONE = "antimojangplus.command.info.none";
    public static final String COMMAND_INFO_MORE = "antimojangplus.command.info.more";
    public static final String COMMAND_INFO_KEYBINDS = "antimojangplus.command.info.keybinds";
    public static final String COMMAND_INFO_CHANNELS = "antimojangplus.command.info.channels";
    public static final String COMMAND_INFO_SHADERS = "antimojangplus.command.info.shaders";
    public static final String COMMAND_INFO_KNOWN_PACKS = "antimojangplus.command.info.knownPacks";
    public static final String COMMAND_INFO_JIJ = "antimojangplus.command.info.jij";
    public static final String WHITELIST_REQUIRING_FALLBACK = "antimojangplus.whitelist.requiringFallback";
    public static final String WHITELIST_SUFFIX_REQUIRED = "antimojangplus.whitelist.suffix.required";
    public static final String WHITELIST_TOOLTIP_REQUIRED_BY = "antimojangplus.whitelist.tooltip.requiredBy";
    public static final String COMMAND_INFO_STATUS_ALLOWED_AUTO = "antimojangplus.command.info.statusAllowedAuto";
    public static final String COMMAND_INFO_STATUS_BLOCKED_AUTO = "antimojangplus.command.info.statusBlockedAuto";
    public static final String COMMAND_INFO_STATUS_ALLOWED_CUSTOM = "antimojangplus.command.info.statusAllowedCustom";
    public static final String COMMAND_INFO_STATUS_ALLOWED_DEP = "antimojangplus.command.info.statusAllowedDep";
    public static final String COMMAND_INFO_STATUS_BLOCKED_CUSTOM = "antimojangplus.command.info.statusBlockedCustom";
    public static final String COMMAND_INFO_STATUS_BLOCKED_OFF = "antimojangplus.command.info.statusBlockedOff";

    public static final String COMMAND_CHANNELS_HEADER = "antimojangplus.command.channels.header";
    public static final String COMMAND_CHANNELS_NONE = "antimojangplus.command.channels.none";
    public static final String COMMAND_CHANNELS_TOTAL = "antimojangplus.command.channels.total";
    public static final String COMMAND_CHANNELS_LEGEND = "antimojangplus.command.channels.legend";

    public static final String COMMAND_MODENTRY_KEYS = "antimojangplus.command.modEntry.keys";
    public static final String COMMAND_MODENTRY_KEYBINDS = "antimojangplus.command.modEntry.keybinds";
    public static final String COMMAND_MODENTRY_CHANNELS = "antimojangplus.command.modEntry.channels";
    public static final String COMMAND_MODENTRY_SHADERS = "antimojangplus.command.modEntry.shaders";
    public static final String COMMAND_MODENTRY_KNOWN_PACKS = "antimojangplus.command.modEntry.knownPacks";

    // AddAccountScreen (session token)
    public static final String ACCOUNT_SCREEN_SESSION_TITLE = "antimojangplus.account.screen.session.title";
    public static final String ACCOUNT_SCREEN_SESSION_LABEL = "antimojangplus.account.screen.sessionLabel";
    public static final String ACCOUNT_SCREEN_SESSION_HINT = "antimojangplus.account.screen.sessionHint";
    public static final String ACCOUNT_SCREEN_REFRESH_LABEL = "antimojangplus.account.screen.refreshLabel";
    public static final String ACCOUNT_SCREEN_REFRESH_HINT = "antimojangplus.account.screen.refreshHint";
    public static final String ACCOUNT_SCREEN_ADD_BUTTON = "antimojangplus.account.screen.addButton";
    public static final String ACCOUNT_SCREEN_CANCEL_BUTTON = "antimojangplus.account.screen.cancelButton";
    public static final String ACCOUNT_ERROR_EMPTY_TOKEN = "antimojangplus.account.error.emptyToken";
    public static final String ACCOUNT_STATUS_VALIDATING = "antimojangplus.account.status.validating";
    public static final String ACCOUNT_SUCCESS_ADDED = "antimojangplus.account.success.added";
    public static final String ACCOUNT_SUCCESS_REFRESH_SUFFIX = "antimojangplus.account.success.refreshSuffix";
    public static final String ACCOUNT_ERROR_INVALID_TOKEN = "antimojangplus.account.error.invalidToken";

    // AddCrackedAccountScreen (offline)
    public static final String ACCOUNT_SCREEN_OFFLINE_TITLE = "antimojangplus.account.screen.offline.title";
    public static final String ACCOUNT_SCREEN_USERNAME_LABEL = "antimojangplus.account.screen.usernameLabel";
    public static final String ACCOUNT_SCREEN_USERNAME_HINT = "antimojangplus.account.screen.usernameHint";
    public static final String ACCOUNT_ERROR_EMPTY_USERNAME = "antimojangplus.account.error.emptyUsername";
    public static final String ACCOUNT_STATUS_ADDING = "antimojangplus.account.status.adding";
    public static final String ACCOUNT_SUCCESS_ADDED_OFFLINE = "antimojangplus.account.success.addedOffline";
    public static final String ACCOUNT_ERROR_FAILED_ADD = "antimojangplus.account.error.failedToAdd";

    // Multiplayer-screen AntiMojangPlus button
    public static final String BUTTON_SETTINGS_TOOLTIP = "antimojangplus.button.settings.tooltip";

    // Config screen tooltips and section buttons
    public static final String BUTTON_RESET_TOOLTIP = "antimojangplus.button.reset.tooltip";
    public static final String BUTTON_RESET_DISABLED_TOOLTIP = "antimojangplus.button.reset.disabled.tooltip";
    public static final String VERSION_TOOLTIP_OUTDATED = "antimojangplus.version.tooltip.outdated";
    public static final String VERSION_TOOLTIP_UPTODATE = "antimojangplus.version.tooltip.upToDate";

    public static final String TOOLTIP_ISOLATE_PACK_CACHE = "antimojangplus.option.isolatePackCache.tooltip";
    public static final String TOOLTIP_BLOCK_LOCAL_PACK_URLS = "antimojangplus.option.blockLocalPackUrls.tooltip";
    public static final String TOOLTIP_STRIP_MOD_SHADERS = "antimojangplus.option.stripModShaders.tooltip";
    public static final String TOOLTIP_CLEAR_CACHE = "antimojangplus.option.clearCache.tooltip";
    public static final String TOOLTIP_KEY_RESOLUTION_SPOOFING = "antimojangplus.option.keyResolutionSpoofing.tooltip";
    public static final String TOOLTIP_FAKE_DEFAULT_KEYBINDS = "antimojangplus.option.fakeDefaultKeybinds.tooltip";
    public static final String TOOLTIP_METEOR_FIX = "antimojangplus.option.meteorFix.tooltip";
    public static final String TOOLTIP_DISABLE_TELEMETRY = "antimojangplus.option.disableTelemetry.tooltip";
    public static final String TOOLTIP_SHOW_ALERTS = "antimojangplus.option.showAlerts.tooltip";
    public static final String TOOLTIP_SHOW_TOASTS = "antimojangplus.option.showToasts.tooltip";
    public static final String TOOLTIP_LOG_DETECTIONS = "antimojangplus.option.logDetections.tooltip";
    public static final String TOOLTIP_DEBUG_ALERTS = "antimojangplus.option.debugAlerts.tooltip";
    public static final String TOOLTIP_DEBUG_COMMAND = "antimojangplus.option.debugCommand.tooltip";

    // Account-management buttons
    public static final String BUTTON_REFRESH_ALL = "antimojangplus.button.refreshAll";
    public static final String BUTTON_REFRESHING = "antimojangplus.button.refreshing";
    public static final String BUTTON_REFRESH_TOOLTIP = "antimojangplus.button.refresh.tooltip";
    public static final String BUTTON_REMOVE = "antimojangplus.button.remove";
    public static final String BUTTON_REMOVE_TOOLTIP = "antimojangplus.button.remove.tooltip";
    public static final String BUTTON_IMPORT = "antimojangplus.button.import";
    public static final String BUTTON_IMPORT_TOOLTIP = "antimojangplus.button.import.tooltip";
    public static final String BUTTON_EXPORT = "antimojangplus.button.export";
    public static final String BUTTON_EXPORT_TOOLTIP = "antimojangplus.button.export.tooltip";

    // Whitelist tab bulk-action buttons
    public static final String BUTTON_ENABLE_ALL = "antimojangplus.button.enableAll";
    public static final String BUTTON_ENABLE_ALL_TOOLTIP = "antimojangplus.button.enableAll.tooltip";
    public static final String BUTTON_DISABLE_ALL = "antimojangplus.button.disableAll";
    public static final String BUTTON_DISABLE_ALL_TOOLTIP = "antimojangplus.button.disableAll.tooltip";

    // Chat-signing mode tooltips
    public static final String CHATSIGNING_SIGN_TOOLTIP = "antimojangplus.chatSigning.sign.tooltip";
    public static final String CHATSIGNING_OFF_TOOLTIP = "antimojangplus.chatSigning.off.tooltip";

    // 1.0.2 additions (network, server access, dashboard, tools, wizard)
    public static final String TAB_NETWORK = "antimojangplus.tab.network";
    public static final String TAB_SERVER_ACCESS = "antimojangplus.tab.serverAccess";
    public static final String TAB_DASHBOARD = "antimojangplus.tab.dashboard";
    public static final String TAB_TOOLS = "antimojangplus.tab.tools";
    public static final String SECTION_ACCESSIBILITY = "antimojangplus.section.accessibility";
    public static final String SECTION_SESSION_HEALTH = "antimojangplus.section.sessionHealth";
    public static final String SECTION_NETWORK = "antimojangplus.section.network";
    public static final String SECTION_ABUSE = "antimojangplus.section.abuse";
    public static final String SECTION_SERVER_ACCESS = "antimojangplus.section.serverAccess";
    public static final String SECTION_PROFILES = "antimojangplus.section.profiles";
    public static final String SECTION_DASHBOARD = "antimojangplus.section.dashboard";
    public static final String SECTION_WARNINGS = "antimojangplus.section.warnings";
    public static final String SECTION_SELF_TEST = "antimojangplus.section.selfTest";
    public static final String SECTION_CONFLICTS = "antimojangplus.section.conflicts";
    public static final String SECTION_RECENT_CHANGES = "antimojangplus.section.recentChanges";
    public static final String SECTION_PRESETS = "antimojangplus.section.presets";
    public static final String SECTION_LOGS_DIAGNOSTICS = "antimojangplus.section.logsDiagnostics";
    public static final String SECTION_CONFIG_FILE = "antimojangplus.section.configFile";
    public static final String SECTION_TOKEN_WARNING = "antimojangplus.section.tokenWarning";
    public static final String OPTION_PACKET_RATE_LIMIT = "antimojangplus.option.packetRateLimit";
    public static final String OPTION_MAX_PACKETS_PER_SECOND = "antimojangplus.option.maxPacketsPerSecond";
    public static final String OPTION_PACKET_BURST = "antimojangplus.option.packetBurst";
    public static final String OPTION_CHANNEL_RATE_LIMIT = "antimojangplus.option.channelRateLimit";
    public static final String OPTION_MAX_PACKETS_PER_CHANNEL = "antimojangplus.option.maxPacketsPerChannel";
    public static final String OPTION_ADAPTIVE_RATE_LIMIT = "antimojangplus.option.adaptiveRateLimit";
    public static final String OPTION_MAX_PACKET_BYTES = "antimojangplus.option.maxPacketBytes";
    public static final String OPTION_ABUSE_BLOCKING = "antimojangplus.option.abuseBlocking";
    public static final String OPTION_STRIP_PACK_FONTS = "antimojangplus.option.stripPackFonts";
    public static final String OPTION_LOCAL_RULES = "antimojangplus.option.localRules";
    public static final String OPTION_ALLOW_ALL_SERVERS = "antimojangplus.option.allowAllServers";
    public static final String OPTION_BYPASS_NAME_BAN = "antimojangplus.option.bypassNameBan";
    public static final String OPTION_PROFILES_ENABLED = "antimojangplus.option.profilesEnabled";
    public static final String OPTION_SAVE_PROFILE = "antimojangplus.option.saveProfile";
    public static final String OPTION_MANAGE_PROFILES = "antimojangplus.option.manageProfiles";
    public static final String OPTION_MANAGE_DOMAINS = "antimojangplus.option.manageDomains";
    public static final String OPTION_TEST_HOST = "antimojangplus.option.testHost";
    public static final String OPTION_OPEN_LOGS = "antimojangplus.option.openLogs";
    public static final String OPTION_COPY_DIAGNOSTICS = "antimojangplus.option.copyDiagnostics";
    public static final String OPTION_CLEAR_METRICS = "antimojangplus.option.clearMetrics";
    public static final String OPTION_RUN_SELF_TEST = "antimojangplus.option.runSelfTest";
    public static final String OPTION_PRESET_BALANCED = "antimojangplus.option.presetBalanced";
    public static final String OPTION_PRESET_MAX_PRIVACY = "antimojangplus.option.presetMaxPrivacy";
    public static final String OPTION_PRESET_COMPATIBILITY = "antimojangplus.option.presetCompatibility";
    public static final String OPTION_COPY_CONFIG = "antimojangplus.option.copyConfig";
    public static final String OPTION_IMPORT_CONFIG = "antimojangplus.option.importConfig";
    public static final String OPTION_BACKUP_NOW = "antimojangplus.option.backupNow";
    public static final String OPTION_RESTORE_BACKUP = "antimojangplus.option.restoreBackup";
    public static final String OPTION_RELOAD_CONFIG = "antimojangplus.option.reloadConfig";
    public static final String OPTION_SETUP_WIZARD = "antimojangplus.option.setupWizard";
    public static final String OPTION_OPEN_CONFIG_FOLDER = "antimojangplus.option.openConfigFolder";
    public static final String OPTION_CLEAR_ACCOUNTS = "antimojangplus.option.clearAccounts";
    public static final String OPTION_COPY_ACCOUNTS = "antimojangplus.option.copyAccounts";
    public static final String OPTION_PANIC = "antimojangplus.option.panic";
    public static final String OPTION_REDUCE_MOTION = "antimojangplus.option.reduceMotion";
    public static final String OPTION_PROFILE_DELETE = "antimojangplus.option.profileDelete";
    public static final String TOOLTIP_PACKET_RATE_LIMIT = "antimojangplus.option.packetRateLimit.tooltip";
    public static final String TOOLTIP_MAX_PACKETS = "antimojangplus.option.maxPacketsPerSecond.tooltip";
    public static final String TOOLTIP_PACKET_BURST = "antimojangplus.option.packetBurst.tooltip";
    public static final String TOOLTIP_CHANNEL_RATE_LIMIT = "antimojangplus.option.channelRateLimit.tooltip";
    public static final String TOOLTIP_MAX_PACKETS_PER_CHANNEL = "antimojangplus.option.maxPacketsPerChannel.tooltip";
    public static final String TOOLTIP_ADAPTIVE_RATE_LIMIT = "antimojangplus.option.adaptiveRateLimit.tooltip";
    public static final String TOOLTIP_MAX_PACKET_BYTES = "antimojangplus.option.maxPacketBytes.tooltip";
    public static final String TOOLTIP_ABUSE_BLOCKING = "antimojangplus.option.abuseBlocking.tooltip";
    public static final String TOOLTIP_STRIP_PACK_FONTS = "antimojangplus.option.stripPackFonts.tooltip";
    public static final String TOOLTIP_LOCAL_RULES = "antimojangplus.option.localRules.tooltip";
    public static final String TOOLTIP_ALLOW_ALL_SERVERS = "antimojangplus.option.allowAllServers.tooltip";
    public static final String TOOLTIP_BYPASS_NAME_BAN = "antimojangplus.option.bypassNameBan.tooltip";
    public static final String TOOLTIP_PROFILES_ENABLED = "antimojangplus.option.profilesEnabled.tooltip";
    public static final String TOOLTIP_PROFILE_SAVE = "antimojangplus.option.saveProfile.tooltip";
    public static final String TOOLTIP_DOMAIN_LIST = "antimojangplus.option.manageDomains.tooltip";
    public static final String TOOLTIP_HOST_TESTER = "antimojangplus.option.testHost.tooltip";
    public static final String TOOLTIP_PANIC = "antimojangplus.option.panic.tooltip";
    public static final String TOOLTIP_DIAGNOSTICS = "antimojangplus.option.copyDiagnostics.tooltip";
    public static final String TOOLTIP_CLEAR_ACCOUNTS = "antimojangplus.option.clearAccounts.tooltip";
    public static final String TOOLTIP_REDUCE_MOTION = "antimojangplus.option.reduceMotion.tooltip";
    public static final String TOOLTIP_WARNING_FIX = "antimojangplus.section.warnings.fix.tooltip";
    public static final String TOOLTIP_PRESET_BALANCED = "antimojangplus.option.presetBalanced.tooltip";
    public static final String TOOLTIP_PRESET_MAX_PRIVACY = "antimojangplus.option.presetMaxPrivacy.tooltip";
    public static final String TOOLTIP_PRESET_COMPATIBILITY = "antimojangplus.option.presetCompatibility.tooltip";
    public static final String BUTTON_CONFIRM = "antimojangplus.button.confirm";
    public static final String BUTTON_TEST = "antimojangplus.button.test";
    public static final String BUTTON_BACK = "antimojangplus.button.back";
    public static final String BUTTON_ADD = "antimojangplus.button.add";
    public static final String BUTTON_COPY = "antimojangplus.button.copy";
    public static final String BUTTON_CLEAR = "antimojangplus.button.clear";
    public static final String BUTTON_PREV = "antimojangplus.button.prev";
    public static final String BUTTON_NEXT_PAGE = "antimojangplus.button.nextPage";
    public static final String BUTTON_APPLY = "antimojangplus.button.apply";
    public static final String BUTTON_DISMISS = "antimojangplus.button.dismiss";
    public static final String BUTTON_EXIT_SAFE_MODE = "antimojangplus.button.exitSafeMode";
    public static final String MSG_ALLOW_ALL_CONFIRM_TITLE = "antimojangplus.msg.allowAll.title";
    public static final String MSG_ALLOW_ALL_CONFIRM = "antimojangplus.msg.allowAll.confirm";
    public static final String MSG_RESET_CONFIRM_TITLE = "antimojangplus.msg.reset.title";
    public static final String MSG_RESET_CONFIRM = "antimojangplus.msg.reset.confirm";
    public static final String MSG_CLEAR_ACCOUNTS_TITLE = "antimojangplus.msg.clearAccounts.title";
    public static final String MSG_CLEAR_ACCOUNTS_CONFIRM = "antimojangplus.msg.clearAccounts.confirm";
    public static final String MSG_RESTORE_CONFIRM = "antimojangplus.msg.restore.confirm";
    public static final String MSG_RULES_DISABLED = "antimojangplus.msg.rules.disabled";
    public static final String MSG_RULES_EMPTY = "antimojangplus.msg.rules.empty";
    public static final String MSG_RULES_LINE = "antimojangplus.msg.rules.count";
    public static final String MSG_NO_WARNINGS = "antimojangplus.msg.warnings.none";
    public static final String MSG_SELF_TEST_SUMMARY = "antimojangplus.msg.selfTest.summary";
    public static final String MSG_BLOCKED_TOTAL = "antimojangplus.msg.dashboard.total";
    public static final String MSG_BLOCKED_TODAY = "antimojangplus.msg.dashboard.today";
    public static final String MSG_PACKETS_DROPPED = "antimojangplus.msg.dashboard.packets";
    public static final String MSG_CONFLICTS_NONE = "antimojangplus.msg.conflicts.none";
    public static final String MSG_NO_RECENT_CHANGES = "antimojangplus.msg.recent.none";
    public static final String MSG_PANIC_ON = "antimojangplus.msg.panic.on";
    public static final String MSG_PANIC_OFF = "antimojangplus.msg.panic.off";
    public static final String MSG_SAFE_MODE = "antimojangplus.msg.safeMode";
    public static final String MSG_ACTIVE_PROFILE = "antimojangplus.msg.profile.active";
    public static final String MSG_PROFILE_COUNT = "antimojangplus.msg.profile.count";
    public static final String MSG_NO_SERVER = "antimojangplus.msg.profile.noServer";
    public static final String MSG_PROFILE_SAVED = "antimojangplus.msg.profile.saved";
    public static final String MSG_PROFILE_SAVE_FAILED = "antimojangplus.msg.profile.saveFailed";
    public static final String MSG_PROFILE_COPIED = "antimojangplus.msg.profile.copied";
    public static final String MSG_PROFILE_DELETED = "antimojangplus.msg.profile.deleted";
    public static final String MSG_NONE = "antimojangplus.msg.none";
    public static final String MSG_PAGE = "antimojangplus.msg.page";
    public static final String MSG_LOG_EMPTY = "antimojangplus.msg.log.empty";
    public static final String MSG_LOG_FILTER_LEVEL = "antimojangplus.msg.log.level";
    public static final String MSG_PRESET_HEADER = "antimojangplus.msg.preset.header";
    public static final String MSG_CUSTOM_COUNT = "antimojangplus.msg.domains.custom";
    public static final String MSG_BUILTIN_COUNT = "antimojangplus.msg.domains.builtin";
    public static final String MSG_DOMAIN_HINT = "antimojangplus.msg.domains.hint";
    public static final String MSG_DOMAIN_INVALID = "antimojangplus.msg.domains.invalid";
    public static final String MSG_DOMAIN_BUILTIN = "antimojangplus.msg.domains.builtinAlready";
    public static final String MSG_DOMAIN_ADDED = "antimojangplus.msg.domains.added";
    public static final String MSG_DOMAIN_REMOVED = "antimojangplus.msg.domains.removed";
    public static final String MSG_TOKEN_WARNING = "antimojangplus.msg.token.warning";
    public static final String WIZARD_TITLE = "antimojangplus.wizard.title";
    public static final String WIZARD_STEP1 = "antimojangplus.wizard.step1";
    public static final String WIZARD_STEP2 = "antimojangplus.wizard.step2";
    public static final String WIZARD_STEP3 = "antimojangplus.wizard.step3";
    public static final String WIZARD_STEP4 = "antimojangplus.wizard.step4";
    public static final String WIZARD_SKIP = "antimojangplus.wizard.skip";
    public static final String WIZARD_BACK = "antimojangplus.wizard.back";
    public static final String WIZARD_NEXT = "antimojangplus.wizard.next";
    public static final String WIZARD_FINISH = "antimojangplus.wizard.finish";

    public static final String COMMAND_PANIC_ON = "antimojangplus.command.panic.on";
    public static final String COMMAND_PANIC_OFF = "antimojangplus.command.panic.off";
    public static final String COMMAND_STATUS_HEADER = "antimojangplus.command.status.header";
    public static final String COMMAND_STATUS_MODULES = "antimojangplus.command.status.modules";
    public static final String COMMAND_STATUS_BLOCKED = "antimojangplus.command.status.blocked";
    public static final String COMMAND_STATUS_PAUSED = "antimojangplus.command.status.paused";

    public static final String ACCOUNT_SHOW_TOKENS = "antimojangplus.account.showTokens";
    public static final String ACCOUNT_HIDE_TOKENS = "antimojangplus.account.hideTokens";
}
