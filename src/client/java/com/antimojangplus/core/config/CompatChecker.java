package com.antimojangplus.core.config;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Detects known conflicting or overlapping mods from installed mod metadata (COMPAT-03, UI-04).
 * Local only: no network calls.
 */
public final class CompatChecker {

    public enum Severity {
        CONFLICT, OVERLAP, INFO
    }

    public record Finding(String modId, String displayName, String version, Severity severity, String note) {}

    private static final Object[][] KNOWN = {
        {"exploitpreventer", Severity.CONFLICT, "Duplicate exploit prevention; use only AntiMojangPlus"},
        {"opsec", Severity.CONFLICT, "Original mod merged into AntiMojangPlus"},
        {"nochatrestrictions", Severity.CONFLICT, "Original mod merged into AntiMojangPlus"},
        {"anarchymod", Severity.CONFLICT, "Original mod merged into AntiMojangPlus"},
        {"ichor", Severity.CONFLICT, "Known incompatible client base"},
        {"labymod", Severity.CONFLICT, "Known incompatible client base"},
        {"nochatreports", Severity.OVERLAP, "Chat signing and telemetry are deferred to it"},
        {"nopryingeyes", Severity.OVERLAP, "Chat signing and telemetry are deferred to it"},
        {"meteor-client", Severity.INFO, "Meteor keybind mixin is cancelled by the Meteor fix"},
        {"essential", Severity.INFO, "Cosmetic client mod; watch for channel conflicts"},
        {"feather", Severity.INFO, "Cosmetic client mod; watch for channel conflicts"}
    };

    private CompatChecker() {}

    public static List<Finding> detect() {
        List<Finding> findings = new ArrayList<>();
        FabricLoader loader = FabricLoader.getInstance();
        for (Object[] row : KNOWN) {
            String id = (String) row[0];
            Severity severity = (Severity) row[1];
            String note = (String) row[2];
            Optional<ModContainer> container = loader.getModContainer(id);
            if (container.isPresent()) {
                ModContainer mod = container.get();
                findings.add(new Finding(
                        id,
                        mod.getMetadata().getName(),
                        mod.getMetadata().getVersion().getFriendlyString(),
                        severity,
                        note));
            }
        }
        return findings;
    }

    public static List<Finding> conflictsAndOverlaps() {
        List<Finding> out = new ArrayList<>();
        for (Finding f : detect()) {
            if (f.severity != Severity.INFO) out.add(f);
        }
        return out;
    }
}
