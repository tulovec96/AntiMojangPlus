package com.antimojangplus.core.config;

import com.antimojangplus.core.policy.RiskWarnings;
import com.antimojangplus.utilities.lang.SecurityLang;
import com.antimojangplus.utilities.lang.SecurityStrings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * First-run setup wizard (CFG-11). Four short steps; skip marks it done.
 */
public class OnboardingScreen extends Screen {

    private final Screen parent;
    private final int step;

    public OnboardingScreen(Screen parent) {
        this(parent, 0);
    }

    private OnboardingScreen(Screen parent, int step) {
        super(SecurityLang.component(SecurityStrings.WIZARD_TITLE));
        this.parent = parent;
        this.step = Math.max(0, Math.min(3, step));
        if (step > 3 || step < 0) {
            // normalized above
        }
    }

    public static void openIfFirstRun(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        if (SecurityConfig.getInstance().getSettings().isOnboardingDone()) return;
        mc.execute(() -> {
            boolean isCurrent;
            //? if >=26.2 {
            /*isCurrent = mc.gui.screen() == parent;*/
            //?} else {
            isCurrent = mc.screen == parent;
            //?}
            if (isCurrent && !SecurityConfig.getInstance().getSettings().isOnboardingDone()) {
                ScreenNav.open(mc, new OnboardingScreen(parent));
            }
        });
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int y = 36;
        int tw = Math.max(40, this.font.width(this.title));
        this.addRenderableWidget(new StringWidget(centerX - tw / 2, y, tw, 12, this.title, this.font));
        y += 22;
        String key = switch (step) {
            case 0 -> SecurityStrings.WIZARD_STEP1;
            case 1 -> SecurityStrings.WIZARD_STEP2;
            case 2 -> SecurityStrings.WIZARD_STEP3;
            default -> SecurityStrings.WIZARD_STEP4;
        };
        for (String line : SecurityLang.tr(key).split("\n")) {
            Component comp = Component.literal(line);
            int w = Math.min(this.width - 30, Math.max(40, this.font.width(comp)));
            this.addRenderableWidget(new StringWidget(centerX - w / 2, y, w, 10, comp, this.font));
            y += 12;
        }
        y += 8;
        if (step == 2) {
            SecuritySettings settings = SecurityConfig.getInstance().getSettings();
            this.addRenderableWidget(Button.builder(Component.literal(
                            SecurityLang.tr(SecurityStrings.OPTION_ALLOW_ALL_SERVERS) + ": " + (settings.isAllowAllBlockedServers() ? "ON" : "OFF")),
                    b -> {
                        settings.setAllowAllBlockedServers(!settings.isAllowAllBlockedServers());
                        SecurityConfig.getInstance().save();
                        reopen();
                    }).bounds(centerX - 155, y, 310, 20).build());
            y += 24;
            this.addRenderableWidget(Button.builder(Component.literal(
                            SecurityLang.tr(SecurityStrings.OPTION_PRESET_MAX_PRIVACY)),
                    b -> {
                        SecurityConfig.getInstance().applyPreset(
                                com.antimojangplus.core.policy.SettingsPresets.Preset.MAX_PRIVACY);
                        reopen();
                    }).bounds(centerX - 155, y, 310, 20).build());
        }
        int bottom = Math.max(y + 30, this.height - 60);
        this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.WIZARD_SKIP), b -> finish())
                .bounds(centerX - 155, bottom, 100, 20).build());
        if (step > 0) {
            this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.WIZARD_BACK),
                    b -> go(step - 1)).bounds(centerX - 50, bottom, 100, 20).build());
        }
        if (step < 3) {
            this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.WIZARD_NEXT),
                    b -> go(step + 1)).bounds(centerX + 55, bottom, 100, 20).build());
        } else {
            this.addRenderableWidget(Button.builder(SecurityLang.component(SecurityStrings.WIZARD_FINISH), b -> finish())
                    .bounds(centerX + 55, bottom, 100, 20).build());
        }
    }

    private void go(int next) {
        ScreenNav.open(this.minecraft, new OnboardingScreen(parent, next));
    }

    private void reopen() {
        ScreenNav.open(this.minecraft, new OnboardingScreen(parent, step));
    }

    private void finish() {
        SecurityConfig config = SecurityConfig.getInstance();
        config.getSettings().setOnboardingDone(true);
        config.save();
        ScreenNav.open(this.minecraft, parent);
    }

    @Override
    public void onClose() {
        finish();
    }
}
