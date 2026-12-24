package com.antimojangplus.mixin.client;

import com.antimojangplus.core.config.OnboardingScreen;
import com.antimojangplus.core.config.SecurityConfigScreen;
import com.antimojangplus.utilities.lang.SecurityLang;
import com.antimojangplus.utilities.lang.SecurityStrings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the AntiMojangPlus settings button to the multiplayer server list screen.
 */
@Mixin(JoinMultiplayerScreen.class)
public abstract class JoinMultiplayerScreenMixin extends Screen {

    @Unique private static final int BUTTON_HEIGHT = 20;
    @Unique private static final int BUTTON_PADDING = 8;
    @Unique private static final int SERVER_LIST_HALF_ROW_WIDTH = 152;
    @Unique private static final boolean WURST_LOADED = FabricLoader.getInstance().isModLoaded("wurst");

    @Unique private Button antimojangplus$settingsButton;

    protected JoinMultiplayerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void antimojangplus$addSettingsButton(CallbackInfo ci) {
        this.antimojangplus$settingsButton = Button.builder(
            Component.literal("AntiMojangPlus"),
            button -> {
                if (this.minecraft != null) {
                    //? if >=26.2 {
                    /*this.minecraft.setScreenAndShow(new SecurityConfigScreen(this));*/
                    //?} else {
                    this.minecraft.setScreen(new SecurityConfigScreen(this));
                    //?}
                }
            }
        )
        .tooltip(Tooltip.create(SecurityLang.component(SecurityStrings.BUTTON_SETTINGS_TOOLTIP)))
        .build();

        antimojangplus$updateButtonPosition();
        this.addRenderableWidget(this.antimojangplus$settingsButton);
        OnboardingScreen.openIfFirstRun(this);
    }

    //? if >=1.21.9 {
    /*@Inject(method = "repositionElements", at = @At("TAIL"))
    private void antimojangplus$onRepositionElements(CallbackInfo ci) {
        antimojangplus$updateButtonPosition();
    }
    *///?}

    @Unique
    private void antimojangplus$updateButtonPosition() {
        if (this.antimojangplus$settingsButton != null) {
            int textWidth = this.font.width(this.antimojangplus$settingsButton.getMessage());
            int buttonWidth = textWidth + BUTTON_PADDING;
            int x = WURST_LOADED
                ? this.width / 2 + SERVER_LIST_HALF_ROW_WIDTH - buttonWidth
                : this.width / 2 - SERVER_LIST_HALF_ROW_WIDTH;
            this.antimojangplus$settingsButton.setX(x);
            this.antimojangplus$settingsButton.setY(6);
            this.antimojangplus$settingsButton.setWidth(buttonWidth);
            //? if >=1.20.2 {
            this.antimojangplus$settingsButton.setHeight(BUTTON_HEIGHT);
            //?}
        }
    }
}
