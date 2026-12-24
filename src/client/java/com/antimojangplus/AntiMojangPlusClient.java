package com.antimojangplus;

import com.antimojangplus.authentication.AccountManager;
import com.antimojangplus.core.command.SecurityCommand;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.policy.StartupGuard;
import com.antimojangplus.core.security.SafeModeState;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SelfTest;
import com.antimojangplus.exploit_prevention.PackStripOverlay;
import com.antimojangplus.exploit_prevention.ShaderStripTracker;
import com.antimojangplus.permissions.ModRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.20.2 {
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
//?}
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*/
//?} else {
import net.minecraft.resources.ResourceLocation;
//?}

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Client-side initialization for the AntiMojangPlus mod.
 * Loads configuration and initializes protection systems.
 */
public class AntiMojangPlusClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        long startNanos = System.nanoTime();
        // Log mod initialization
        AntiMojangPlus.LOGGER.info("{} v{} - Privacy protection for Minecraft", AntiMojangPlus.MOD_NAME, AntiMojangPlus.getVersion());
        AntiMojangPlus.LOGGER.info("Protecting against: TrackPack, Key Resolution Exploit, Client Fingerprinting");

        // Safe mode marker (FUT-01): an unclean shutdown enables safe mode once.
        StartupGuard.State state = StartupGuard.begin(SecurityConfig.getConfigDir());
        if (state.crashDetected()) {
            SecurityManager.getInstance().setPaused(true, "safe-mode");
            SafeModeState.setAutoActivated(true);
            AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Previous launch did not exit cleanly; safe mode is ON (protections paused).");
        }

        SecurityConfig.getInstance();
        SecurityCommand.register();
        AccountManager.getInstance(); // Load saved accounts

        // Scan for registered channels after all mods have initialized
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            ModRegistry.scanInstalledModNamespaces(); // Scan assets/data namespaces for all installed mods
            ModRegistry.inferJijNamespaceAliases();  // must run before scanRegisteredChannels
            scanRegisteredChannels();
            // Fallback: scan mods for language files if mixin didn't catch them
            scanModsForLanguageFiles();
            scanModsForShaders();
            ModRegistry.indexKnownPackOwners();
            // Initial closure seed; further rebuilds run via SecurityConfig.save().
            ModRegistry.rebuildDependencyClosure();
            SelfTest.setStartupMs((System.nanoTime() - startNanos) / 1_000_000L);
            SelfTest.runAndLog();
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (SafeModeState.wasAutoActivated() && SecurityManager.getInstance().isPaused()) {
                // Stay in safe mode until the user explicitly exits it in the dashboard.
                return;
            }
            StartupGuard.markHealthy(SecurityConfig.getConfigDir());
        });

        ClientTickEvents.END_CLIENT_TICK.register(PackStripOverlay::tryShowNext);
        ClientTickEvents.END_CLIENT_TICK.register(client -> ShaderStripTracker.flushPending());

        AntiMojangPlus.LOGGER.info("AntiMojangPlus client protection initialized");
    }

    /**
     * Scan for all registered channels from Fabric API.
     * This runs after all mods have initialized, so we capture
     * channels before the user opens the whitelist menu.
     */
    private void scanRegisteredChannels() {
        int channelCount = 0;

        channelCount += scanChannelSource(ClientPlayNetworking::getGlobalReceivers, "play channels");
        //? if >=1.20.2 {
        channelCount += scanChannelSource(ClientConfigurationNetworking::getGlobalReceivers, "config channels");
        //?}
        channelCount += scanChannelSource(ClientPlayNetworking::getReceived, "play received channels");
        channelCount += scanChannelSource(ClientPlayNetworking::getSendable, "play sendable channels");
        //? if >=1.20.2 {
        channelCount += scanChannelSource(ClientConfigurationNetworking::getReceived, "config received channels");
        channelCount += scanChannelSource(ClientConfigurationNetworking::getSendable, "config sendable channels");
        //?}

        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Scanned {} mod channels at startup", channelCount);
    }

    //? if >=1.21.11 {
    /*private int scanChannelSource(Supplier<Set<Identifier>> source, String label) {*/
    //?} else {
    private int scanChannelSource(Supplier<Set<ResourceLocation>> source, String label) {
    //?}
        try {
            int count = 0;
            for (var channel : source.get()) {
                // null = vanilla minecraft: channel (nothing to track); else the owning mod.
                String owner = ModRegistry.resolveOwningModForChannel(channel.getNamespace(), channel.getPath());
                if (owner == null) continue;
                ModRegistry.recordChannel(owner, channel);
                count++;
            }
            return count;
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Could not scan {}: {}", label, e.getMessage());
            return 0;
        }
    }

    /**
     * Fallback: Scan all mods for language files and register them.
     * This handles cases where the ClientLanguageMixin doesn't work
     * (e.g., if the method signature changed in a new Minecraft version).
     */
    private void scanModsForLanguageFiles() {
        int modsWithLang = 0;
        int modsAdded = 0;

        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String modId = mod.getMetadata().getId();

            if (ModRegistry.PLATFORM_MODS.contains(modId)) continue;
            // Skip JIJ children: their lang already loads via their host's mixin.
            if (mod.getContainingMod().isPresent()) continue;

            // Check if this mod already has translation keys tracked
            ModRegistry.ModInfo existingInfo = ModRegistry.getModInfo(modId);
            if (existingInfo != null && existingInfo.hasTranslationKeys()) {
                modsWithLang++;
                continue;
            }

            // Check if this mod has language files in any of its asset namespaces
            boolean found = false;
            for (Path rootPath : mod.getRootPaths()) {
                Path assetsDir = rootPath.resolve("assets");
                if (!Files.isDirectory(assetsDir)) continue;
                try (var nsStream = Files.list(assetsDir)) {
                    for (Path nsDir : (Iterable<Path>) nsStream::iterator) {
                        if (!Files.isDirectory(nsDir)) continue;
                        Path langFile = nsDir.resolve("lang/en_us.json");
                        if (Files.exists(langFile)) {
                            found = true;
                            try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(langFile))) {
                                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                                int keyCount = 0;
                                for (String key : json.keySet()) {
                                    ModRegistry.recordTranslationKey(modId, key);
                                    keyCount++;
                                }
                                if (keyCount > 0) {
                                    AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Fallback: Registered {} translation keys for mod '{}' (ns: {})", keyCount, modId, nsDir.getFileName());
                                    modsWithLang++;
                                    modsAdded++;
                                }
                            } catch (Exception e) {
                                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Could not read language file for {} ({}): {}", modId, langFile, e.getMessage());
                            }
                        }
                    }
                } catch (Exception ignored) {}
            }

            // If no language file found, still count if mod has channels
            if (!found && existingInfo != null && existingInfo.hasChannels()) {
                modsWithLang++;
            }
        }

        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Fallback scan added {} mods with translation keys", modsAdded);
        AntiMojangPlus.LOGGER.debug("[ModRegistry] Total: {} whitelistable mods, {} translation keys, {} keybinds",
            modsWithLang, ModRegistry.getTranslationKeyCount(), ModRegistry.getKeybindCount());
    }

    /** Record each mod's {@code assets/<ns>/shaders/} files (for {@code /antimojangplus info} + the strip's owner cache). */
    private void scanModsForShaders() {
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            String modId = mod.getMetadata().getId();
            if (ModRegistry.PLATFORM_MODS.contains(modId)) continue;
            if (mod.getContainingMod().isPresent()) continue; // JIJ children roll up to host

            for (Path rootPath : mod.getRootPaths()) {
                Path assets = rootPath.resolve("assets");
                if (!Files.isDirectory(assets)) continue;
                try (var namespaces = Files.list(assets)) {
                    namespaces.filter(Files::isDirectory).forEach(nsDir -> {
                        String ns = nsDir.getFileName().toString().replace("/", "");
                        if ("minecraft".equals(ns)) return; // vanilla shaders are never per-mod stripped
                        Path shadersDir = nsDir.resolve("shaders");
                        if (!Files.isDirectory(shadersDir)) return;
                        try (var files = Files.walk(shadersDir)) {
                            files.filter(Files::isRegularFile).forEach(f ->
                                ModRegistry.recordShader(modId, ns,
                                    "shaders/" + shadersDir.relativize(f).toString().replace('\\', '/')));
                        } catch (Exception e) {
                            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] shader walk failed for {} ({}): {}", modId, ns, e.getMessage());
                        }
                    });
                } catch (Exception e) {
                    AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] shader scan failed for {}: {}", modId, e.getMessage());
                }
            }
        }
    }
}
