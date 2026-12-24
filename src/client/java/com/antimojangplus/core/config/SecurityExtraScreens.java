package com.antimojangplus.core.config;

import com.antimojangplus.authentication.AccountManager;
import com.antimojangplus.core.policy.AuditLog;
import com.antimojangplus.core.policy.ClipboardGuard;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.policy.RuleTester;
import com.antimojangplus.core.policy.ServerProfile;
import com.antimojangplus.core.policy.SettingsPresets;
import com.antimojangplus.server_access.DomainAllowlist;
import com.antimojangplus.utilities.lang.SecurityLang;
import com.antimojangplus.utilities.lang.SecurityStrings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Small helper screens used by the settings screen. */
final class ScreenNav {
    private ScreenNav() {}

    static void open(Minecraft mc, Screen screen) {
        //? if >=26.2 {
        /*mc.setScreenAndShow(screen);*/
        //?} else {
        mc.setScreen(screen);
        //?}
    }

    static void backTo(Minecraft mc, Screen parent) {
        if (parent instanceof SecurityConfigScreen configScreen) {
            configScreen.refreshScreen();
        } else {
            open(mc, parent);
        }
    }
}

/** Simple confirmation screen (CFG-08, CFG-15, PRIV-07). */
final class ConfirmActionScreen extends Screen {
    private final Screen parent;
    private final List<Component> lines;
    private final Runnable onConfirm;

    ConfirmActionScreen(Screen parent, Component title, List<Component> lines, Runnable onConfirm) {
        super(title);
        this.parent = parent;
        this.lines = lines == null ? List.of() : lines;
        this.onConfirm = onConfirm;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 36;
        int titleWidth = Math.max(40, this.font.width(this.title));
        this.addRenderableWidget(new StringWidget(centerX - titleWidth / 2, y, titleWidth, 12, this.title, this.font));
        y += 22;
        int shown = 0;
        for (Component line : lines) {
            if (shown >= 8) break;
            int w = Math.min(this.width - 40, Math.max(40, this.font.width(line)));
            this.addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, line, this.font));
            y += 14;
            shown++;
        }
        int buttonY = Math.max(y + 14, this.height - 50);
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_CONFIRM), b -> {
            onConfirm.run();
            ScreenNav.backTo(this.minecraft, parent);
        }).bounds(centerX - 155, buttonY, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.ACCOUNT_SCREEN_CANCEL_BUTTON),
                b -> ScreenNav.backTo(this.minecraft, parent)).bounds(centerX + 5, buttonY, 150, 20).build());
    }

    @Override
    public void onClose() {
        ScreenNav.backTo(this.minecraft, parent);
    }
}

/** Host/channel rule tester screen (SEC-08, FUT-04). */
final class RuleTesterScreen extends Screen {
    private final Screen parent;
    private final String initial;
    private final List<String> results;
    private EditBox input;

    RuleTesterScreen(Screen parent, String initial, List<String> results) {
        super(SecurityLang.component(SecurityStrings.OPTION_TEST_HOST));
        this.parent = parent;
        this.initial = initial == null ? "" : initial;
        this.results = results == null ? List.of() : results;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 28;
        Component title = this.title;
        int tw = Math.max(40, this.font.width(title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, title, this.font));
        y += 20;
        this.input = new EditBox(this.font, centerX - 150, y, 300, 20,
                SecurityLang.component(SecurityStrings.OPTION_TEST_HOST));
        this.input.setMaxLength(256);
        this.input.setHint(SecurityLang.component(SecurityStrings.MSG_DOMAIN_HINT));
        this.input.setValue(this.initial);
        this.addRenderableWidget(this.input);
        this.setInitialFocus(this.input);

        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_TEST), b -> runTest())
                .bounds(centerX - 155, y + 26, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.ACCOUNT_SCREEN_CANCEL_BUTTON),
                b -> ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 4, 0)))
                .bounds(centerX + 5, y + 26, 150, 20).build());

        y += 54;
        for (String line : this.results) {
            if (y > this.height - 20) break;
            Component comp = Component.literal(line);
            int w = Math.min(this.width - 30, Math.max(40, this.font.width(comp)));
            this.addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, comp, this.font));
            y += 12;
        }
    }

    @Override
    public void onClose() {
        ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 4, 0));
    }

    private void runTest() {
        String query = this.input == null ? "" : this.input.getValue().trim();
        List<RuleTester.Match> matches;
        SecurityConfig config = SecurityConfig.getInstance();
        if (query.contains(":") && !query.contains(".") && !query.contains("/")) {
            matches = RuleTester.testChannel(query, config.getProfiles(), config.getLocalRules());
        } else if (query.contains(":")) {
            matches = RuleTester.testChannel(query, config.getProfiles(), config.getLocalRules());
        } else {
            matches = RuleTester.testHost(query, config.isAllowAllBlockedServers(),
                    config.getProfiles(), config.getLocalRules());
        }
        List<String> lines = new ArrayList<>();
        for (RuleTester.Match m : matches) {
            String line = "[" + m.source() + "] " + m.reason() + (m.pattern().isEmpty() ? "" : " (" + m.pattern() + ")");
            lines.add(InputTrim.trim(line, 90));
        }
        ScreenNav.open(this.minecraft, new RuleTesterScreen(parent, query, lines));
    }
}

/** Small local truncation helper for UI labels. */
final class InputTrim {
    private InputTrim() {}

    static String trim(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, Math.max(0, max - 3)) + "...";
    }
}

/** Custom domain list editor (CFG-03). */
final class DomainListScreen extends Screen {
    private final Screen parent;
    private final String message;
    private EditBox input;

    DomainListScreen(Screen parent, String message) {
        super(SecurityLang.component(SecurityStrings.OPTION_MANAGE_DOMAINS));
        this.parent = parent;
        this.message = message == null ? "" : message;
    }

    @Override
    protected void init() {
        SecurityConfig config = SecurityConfig.getInstance();
        int centerX = this.width / 2;
        int y = 24;
        Component title = this.title;
        int tw = Math.max(40, this.font.width(title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, title, this.font));
        y += 18;
        this.input = new EditBox(this.font, centerX - 150, y, 210, 20,
                SecurityLang.component(SecurityStrings.OPTION_MANAGE_DOMAINS));
        this.input.setMaxLength(253);
        this.input.setHint(SecurityLang.component(SecurityStrings.MSG_DOMAIN_HINT));
        this.addRenderableWidget(this.input);
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_ADD), b -> addDomain())
                .bounds(centerX + 65, y, 85, 20).build());
        y += 26;
        if (!message.isEmpty()) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10, Component.literal(message), this.font));
        }
        y += 16;
        List<String> custom = DomainAllowlist.getCustomDomains();
        String count = SecurityLang.tr(SecurityStrings.MSG_CUSTOM_COUNT, custom.size());
        this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10, Component.literal(count), this.font));
        y += 14;
        int shown = 0;
        for (String domain : custom) {
            if (shown >= 8 || y > this.height - 60) break;
            final String target = domain;
            this.addRenderableWidget(Button.builder(
                    Component.literal(SecurityLang.tr(SecurityStrings.OPTION_PROFILE_DELETE, domain)),
                    b -> removeDomain(target)).bounds(centerX - 150, y, 300, 18).build());
            y += 21;
            shown++;
        }
        if (custom.size() > shown) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10,
                    Component.literal("+" + (custom.size() - shown) + " ..."), this.font));
            y += 14;
        }
        String builtIn = SecurityLang.tr(SecurityStrings.MSG_BUILTIN_COUNT, DomainAllowlist.getBuiltInDomains().size());
        this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10, Component.literal(builtIn), this.font));
        int bottom = this.height - 34;
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_BACK),
                b -> ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 5, 0)))
                .bounds(centerX - 75, bottom, 150, 20).build());
    }

    @Override
    public void onClose() {
        ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 5, 0));
    }

    private void addDomain() {
        String raw = this.input == null ? "" : this.input.getValue().trim();
        String canonical = DomainAllowlist.canonicalPattern(raw);
        SecurityConfig config = SecurityConfig.getInstance();
        String msg;
        if (canonical == null) {
            msg = SecurityLang.tr(SecurityStrings.MSG_DOMAIN_INVALID);
        } else if (DomainAllowlist.isBuiltIn(canonical)) {
            msg = SecurityLang.tr(SecurityStrings.MSG_DOMAIN_BUILTIN);
        } else {
            config.getSettings().getCustomDomains().add(canonical);
            config.save();
            msg = SecurityLang.tr(SecurityStrings.MSG_DOMAIN_ADDED, canonical);
        }
        ScreenNav.open(this.minecraft, new DomainListScreen(parent, msg));
    }

    private void removeDomain(String domain) {
        SecurityConfig config = SecurityConfig.getInstance();
        config.getSettings().getCustomDomains().remove(domain);
        config.save();
        ScreenNav.open(this.minecraft, new DomainListScreen(parent,
                SecurityLang.tr(SecurityStrings.MSG_DOMAIN_REMOVED, domain)));
    }
}

/** In-game log viewer (UI-02). */
final class LogViewerScreen extends Screen {
    private static final String[] LEVELS = {"ALL", "SECURITY", "WARN", "ERROR", "INFO"};
    private static final String[] CATEGORIES = {"", "PACKET", "CHANNEL", "TRANSLATION", "LOCAL_HTTP", "SHADER"};

    private final Screen parent;
    private final int page;
    private final int levelIndex;
    private final int categoryIndex;

    LogViewerScreen(Screen parent, int page, int levelIndex, int categoryIndex) {
        super(SecurityLang.component(SecurityStrings.OPTION_OPEN_LOGS));
        this.parent = parent;
        this.page = Math.max(0, page);
        this.levelIndex = Math.floorMod(levelIndex, LEVELS.length);
        this.categoryIndex = Math.floorMod(categoryIndex, CATEGORIES.length);
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 20;
        List<AuditLog.Entry> entries = AuditLog.filter(LEVELS[levelIndex],
                CATEGORIES[categoryIndex].isEmpty() ? null : CATEGORIES[categoryIndex]);
        int pageSize = 12;
        int totalPages = Math.max(1, (entries.size() + pageSize - 1) / pageSize);
        int safePage = Math.min(page, totalPages - 1);
        int start = safePage * pageSize;
        int end = Math.min(entries.size(), start + pageSize);

        Component title = this.title;
        int tw = Math.max(40, this.font.width(title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, title, this.font));
        y += 16;
        Component filter = Component.literal(SecurityLang.tr(SecurityStrings.MSG_LOG_FILTER_LEVEL, LEVELS[levelIndex])
                + " / " + (CATEGORIES[categoryIndex].isEmpty() ? "ALL" : CATEGORIES[categoryIndex])
                + "  " + SecurityLang.tr(SecurityStrings.MSG_PAGE, safePage + 1, totalPages));
        int fw = Math.min(this.width - 20, Math.max(40, this.font.width(filter)));
        this.addRenderableWidget(new StringWidget(centerX - fw / 2, y, fw, 10, filter, this.font));
        y += 14;

        if (entries.isEmpty()) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10,
                    SecurityLang.component(SecurityStrings.MSG_LOG_EMPTY), this.font));
        } else {
            for (int i = start; i < end; i++) {
                AuditLog.Entry e = entries.get(i);
                String text = InputTrim.trim(e.format(), 100);
                this.addRenderableWidget(new StringWidget(centerX - 190, y, 380, 10, Component.literal(text), this.font));
                y += 12;
            }
        }

        int bottom = this.height - 52;
        this.addRenderableWidget(Button.builder(Component.literal(SecurityLang.tr(SecurityStrings.MSG_LOG_FILTER_LEVEL,
                LEVELS[levelIndex])), b -> ScreenNav.open(this.minecraft,
                new LogViewerScreen(parent, safePage, levelIndex + 1, categoryIndex)))
                .bounds(centerX - 155, bottom, 150, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(CATEGORIES[categoryIndex].isEmpty()
                        ? "Category: ALL" : "Category: " + CATEGORIES[categoryIndex]), b -> ScreenNav.open(this.minecraft,
                new LogViewerScreen(parent, 0, levelIndex, categoryIndex + 1)))
                .bounds(centerX + 5, bottom, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_PREV), b -> ScreenNav.open(this.minecraft,
                new LogViewerScreen(parent, Math.max(0, safePage - 1), levelIndex, categoryIndex)))
                .bounds(centerX - 155, bottom + 24, 70, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_NEXT_PAGE), b -> ScreenNav.open(this.minecraft,
                new LogViewerScreen(parent, Math.min(totalPages - 1, safePage + 1), levelIndex, categoryIndex)))
                .bounds(centerX - 80, bottom + 24, 70, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_COPY), b -> {
                    StringBuilder sb = new StringBuilder();
                    for (AuditLog.Entry e : entries) sb.append(e.format()).append('\n');
                    ClipboardGuard.copySensitive(sb.toString());
                }).bounds(centerX - 5, bottom + 24, 70, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_CLEAR), b -> {
                    AuditLog.clear();
                    ScreenNav.open(this.minecraft, new LogViewerScreen(parent, 0, levelIndex, categoryIndex));
                }).bounds(centerX + 70, bottom + 24, 70, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_BACK),
                b -> ScreenNav.backTo(this.minecraft, parent)).bounds(centerX - 75, bottom + 48, 150, 20).build());
    }

    @Override
    public void onClose() {
        ScreenNav.backTo(this.minecraft, parent);
    }
}

/** Shows the preset diff before applying (CFG-05). */
final class PresetPreviewScreen extends Screen {
    private final Screen parent;
    private final SettingsPresets.Preset preset;
    private final List<String> diff;

    PresetPreviewScreen(Screen parent, SettingsPresets.Preset preset) {
        super(SecurityLang.component(SecurityStrings.SECTION_PRESETS));
        this.parent = parent;
        this.preset = preset;
        SecuritySettings current = SecurityConfig.getInstance().getSettings();
        SecuritySettings candidate = new SecuritySettings();
        candidate.copyFrom(current);
        SettingsPresets.apply(preset, candidate);
        this.diff = SettingsPresets.diff(current, candidate);
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 32;
        String headerText = SecurityLang.tr(SecurityStrings.MSG_PRESET_HEADER, preset.name(), diff.size());
        this.addRenderableWidget(new StringWidget(centerX - 180, y, 360, 12, Component.literal(headerText), this.font));
        y += 20;
        int shown = 0;
        for (String key : diff) {
            if (shown >= 10) break;
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10,
                    Component.literal("• " + key), this.font));
            y += 12;
            shown++;
        }
        if (diff.size() > shown) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10,
                    Component.literal("+" + (diff.size() - shown) + " ..."), this.font));
        }
        int bottom = Math.max(y + 20, this.height - 50);
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_APPLY), b -> {
            SecurityConfig.getInstance().applyPreset(preset);
            ScreenNav.backTo(this.minecraft, parent);
        }).bounds(centerX - 155, bottom, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.ACCOUNT_SCREEN_CANCEL_BUTTON),
                b -> ScreenNav.backTo(this.minecraft, parent)).bounds(centerX + 5, bottom, 150, 20).build());
    }

    @Override
    public void onClose() {
        ScreenNav.backTo(this.minecraft, parent);
    }
}

/** Per-server profile list with copy/delete and add-from-current-server (CFG-10, SEC-07). */
final class ProfilesScreen extends Screen {
    private final Screen parent;
    private final int page;
    private final String message;
    private EditBox nameInput;

    ProfilesScreen(Screen parent, int page, String message) {
        super(SecurityLang.component(SecurityStrings.OPTION_MANAGE_PROFILES));
        this.parent = parent;
        this.page = Math.max(0, page);
        this.message = message == null ? "" : message;
    }

    @Override
    protected void init() {
        SecurityConfig config = SecurityConfig.getInstance();
        int centerX = this.width / 2;
        int y = 22;
        Component title = this.title;
        int tw = Math.max(40, this.font.width(title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, title, this.font));
        y += 18;
        this.nameInput = new EditBox(this.font, centerX - 150, y, 180, 20,
                SecurityLang.component(SecurityStrings.OPTION_MANAGE_PROFILES));
        this.nameInput.setMaxLength(PolicyLimits.MAX_PROFILE_NAME_LENGTH);
        this.nameInput.setHint(Component.literal("profile name"));
        this.addRenderableWidget(this.nameInput);
        String server = config.getCurrentServer();
        Button save = Button.builder(SecurityLang.component(SecurityStrings.OPTION_SAVE_PROFILE), b -> {
            String name = nameInput == null ? "" : nameInput.getValue().trim();
            String msg;
            if (name.isEmpty()) {
                msg = SecurityLang.tr(SecurityStrings.MSG_PROFILE_SAVE_FAILED);
            } else if (config.saveProfileForCurrentServer(name)) {
                msg = SecurityLang.tr(SecurityStrings.MSG_PROFILE_SAVED, name);
            } else {
                msg = SecurityLang.tr(SecurityStrings.MSG_PROFILE_SAVE_FAILED);
            }
            ScreenNav.open(this.minecraft, new ProfilesScreen(parent, 0, msg));
        }).bounds(centerX + 35, y, 115, 20).build();
        save.active = server != null && !server.isEmpty() && !"unknown".equals(server);
        this.addRenderableWidget(save);
        y += 24;
        String info = server == null || server.isEmpty() || "unknown".equals(server)
                ? SecurityLang.tr(SecurityStrings.MSG_NO_SERVER)
                : SecurityLang.tr(SecurityStrings.MSG_ACTIVE_PROFILE,
                config.getActiveProfileName() == null ? "-" : config.getActiveProfileName());
        this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10, Component.literal(info), this.font));
        y += 14;
        if (!message.isEmpty()) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10, Component.literal(message), this.font));
            y += 14;
        }

        List<ServerProfile> all = config.getProfiles().all();
        int pageSize = 6;
        int totalPages = Math.max(1, (all.size() + pageSize - 1) / pageSize);
        int safePage = Math.min(page, totalPages - 1);
        int start = safePage * pageSize;
        int end = Math.min(all.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            ServerProfile p = all.get(i);
            String label = InputTrim.trim(p.getName() + " [" + p.getMatch() + "]", 28);
            this.addRenderableWidget(Button.builder(Component.literal("Copy " + label), b -> {
                int n = 2;
                String newName;
                do {
                    newName = InputTrim.trim(p.getName(), 48) + "-" + n;
                    n++;
                } while (config.getProfiles().get(newName) != null && n < 50);
                boolean ok = config.copyProfile(p.getName(), newName);
                ScreenNav.open(this.minecraft, new ProfilesScreen(parent, safePage,
                        SecurityLang.tr(ok ? SecurityStrings.MSG_PROFILE_COPIED : SecurityStrings.MSG_PROFILE_SAVE_FAILED, newName)));
            }).bounds(centerX - 155, y, 152, 18).build());
            this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.OPTION_PROFILE_DELETE),
                    b -> {
                        boolean ok = config.deleteProfile(p.getName());
                        ScreenNav.open(this.minecraft, new ProfilesScreen(parent, 0,
                                SecurityLang.tr(ok ? SecurityStrings.MSG_PROFILE_DELETED : SecurityStrings.MSG_PROFILE_SAVE_FAILED, p.getName())));
                    }).bounds(centerX + 3, y, 152, 18).build());
            y += 21;
        }
        if (all.isEmpty()) {
            this.addRenderableWidget(new StringWidget(centerX - 150, y, 300, 10,
                    SecurityLang.component(SecurityStrings.MSG_NONE), this.font));
            y += 14;
        }
        int bottom = this.height - 54;
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_PREV),
                b -> ScreenNav.open(this.minecraft, new ProfilesScreen(parent, Math.max(0, safePage - 1), "")))
                .bounds(centerX - 155, bottom, 100, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal(SecurityLang.tr(SecurityStrings.MSG_PAGE, safePage + 1, totalPages)), b -> {})
                .bounds(centerX - 50, bottom, 100, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_NEXT_PAGE),
                b -> ScreenNav.open(this.minecraft, new ProfilesScreen(parent, Math.min(totalPages - 1, safePage + 1), "")))
                .bounds(centerX + 55, bottom, 100, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_BACK),
                b -> ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 5, 0)))
                .bounds(centerX - 75, bottom + 24, 150, 20).build());
    }

    @Override
    public void onClose() {
        ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 5, 0));
    }
}

/** Token plain-text warning screen shown once before the accounts tab (PRIV-01). */
final class TokenWarningScreen extends Screen {
    private final Screen parent;

    TokenWarningScreen(Screen parent) {
        super(SecurityLang.component(SecurityStrings.SECTION_TOKEN_WARNING));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 36;
        int tw = Math.max(40, this.font.width(this.title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, this.title, this.font));
        y += 22;
        String[] lines = SecurityLang.tr(SecurityStrings.MSG_TOKEN_WARNING).split("\n");
        for (String line : lines) {
            Component c = Component.literal(line);
            int w = Math.min(this.width - 30, Math.max(40, this.font.width(c)));
            this.addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, c, this.font));
            y += 12;
        }
        int bottom = this.height - 60;
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.OPTION_OPEN_CONFIG_FOLDER), b -> {
            try {
                openInOs(SecurityConfig.getConfigDir().toFile());
            } catch (Throwable ignored) {
            }
        }).bounds(centerX - 155, bottom, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.OPTION_CLEAR_ACCOUNTS), b -> {
            AccountManager.getInstance().clearAll();
            dismissAndBack();
        }).bounds(centerX + 5, bottom, 150, 20).build());
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.BUTTON_DISMISS), b -> dismissAndBack())
                .bounds(centerX - 75, bottom + 24, 150, 20).build());
    }

    @Override
    public void onClose() {
        dismissAndBack();
    }

    private void dismissAndBack() {
        SecurityConfig config = SecurityConfig.getInstance();
        config.getSettings().setTokenWarningShown(true);
        config.save();
        ScreenNav.open(this.minecraft, new SecurityConfigScreen(parent, 3, 0));
    }

    private static void openInOs(java.io.File file) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(file);
                return;
            }
        } catch (Throwable ignored) {
        }
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("explorer", file.getAbsolutePath()).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", file.getAbsolutePath()).start();
            } else {
                new ProcessBuilder("xdg-open", file.getAbsolutePath()).start();
            }
        } catch (Throwable ignored) {
        }
    }
}

/** Ready-made safety actions shared by the accounts tab. */
final class AccountUiActions {
    private AccountUiActions() {}

    static void openMicrosoftSecurityPage() {
        String url = "https://account.microsoft.com/security";
        try {
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
                return;
            }
        } catch (Throwable ignored) {
        }
        ClipboardGuard.copySensitive(url);
    }
}
