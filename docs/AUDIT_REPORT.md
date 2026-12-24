# Audit Report - AntiMojangPlus & Exploit Prevention Mod

Date: 2026-12-24
Scope: four mod folders in the working directory. Originals were not modified.

## 1. Discovered mods

| Folder | Mod id | Loader / target | License | Purpose |
|---|---|---|---|---|
| `ExploitPreventer-master` | `exploitpreventer` | Fabric, MC 1.21.9-26.4 (Stonecutter) | MIT | Blocks client-side exploits: sign translation/key probes, local HTTP requests via resource packs, pack-cache fingerprinting |
| `OpSec` | `opsec` | Fabric, MC 1.20.1-26.4 (Stonecutter) | GPL-3.0-only | Anti-fingerprinting: brand/channel/known-pack spoofing, shader/pack stripping, key resolution protection, chat signing, telemetry block, account manager |
| `No-Chat-Restrictions` | `nochatrestrictions` | Fabric/Forge/NeoForge, MC 26.4, Java 25 | WTFPL | Removes chat/social restrictions, disables telemetry by default, bypasses local name-ban gate |
| `AnarchyMod` | `anarchymod` | Fabric, MC 1.9.4-26.3 (Stonecutter) | MIT | Local offline allowlist for the Mojang blocked-server check; 1.21.11 GUI for custom domains |

## 2. Security feature map (per mod)

### ExploitPreventer
- `Modules.TRANSLATION_KEY`, `FINGERPRINTING`, `LOCAL_HTTP_REQUEST` toggles in `config/ExploitPreventer.json`.
- `TranslationFilter` marks components decoded from server packets and filters translatable/keybind components by mod ownership.
- `HttpUtilMixin` blocks resource-pack requests to local/private addresses and follows redirects manually.
- `DownloadQueueMixin` isolates the pack cache per account.
- `MixinConfigPlugin` conditionally applies mixins.

### OpSec
- `SecuritySettings` + `SecurityConfig` (`config/opsec.json`) with JSON validation and enum migration.
- Translation/keybind protection (`TranslatableContentsMixin`, `KeybindContentsMixin`, `PacketDecoderMixin`, `PacketProcessorMixin`, `ClientLanguageMixin`).
- Brand spoof (`ClientBrandRetrieverMixin`), outbound channel filtering (`ClientConnectionMixin`, `ChannelRegistrationMixin`), inbound filtering (`PayloadTypeRegistryImplMixin`, `AbstractChanneledNetworkAddonMixin`), known-pack filtering (`KnownPacksManagerMixin`).
- Resource-pack protections: `HttpUtilMixin` (local URL), `DownloadQueueMixin`/`LegacyDownloadedPackSourceMixin` (cache isolation), `ShaderStripTracker` + pack mixins (shader strip), `LangOnlyPackResources`/`PackStripHandler` (pack strip), `ResourcePackGuard` (cache clearing with path check).
- Chat signing (`ServerboundChatPacketMixin`, `ClientPacketListenerMixin`), telemetry (`YggdrasilUserApiServiceMixin`), chat options UI (`ChatOptionsScreenMixin`).
- Account manager (`authentication/AccountManager`, `SessionAccount`, `CrackedAccount`) with token validation/refresh/import/export.
- Mod registry/whitelist (`permissions/ModRegistry`) and debug command (`core/command/SecurityCommand`).
- Removed in unified: `UpdateChecker`, `JarIntegrityChecker`, `UpdateScreen`, `TamperWarningScreen`, integrity `TitleScreenMixin` (outbound GitHub calls).

### No-Chat-Restrictions
- `MixinMinecraft` wraps `UserApiService`/`UserProperties`, forces CHAT_ALLOWED / SERVERS_ALLOWED / REALMS_ALLOWED / FRIENDS_ENABLED, optionally telemetry and profanity filter, and `isNameBanned` returns false.
- `NCRConfig` (`NoChatRestrictions.json`) with `enableMod`, `allowTelemetry`, `allowProfanityFilter`.
- `NCRMixinPlugin` gates mixin application on `enableMod`.
- Forge and NeoForge trees duplicate the Fabric logic.

### AnarchyMod
- `Domains` validates hostnames (IDN, length, wildcard, port suffix) and matches built-in + custom allowlist entries.
- `BlockedServersMixin` returns `false` from `BlockedServers.isBlockedServerHostName` for listed hosts.
- `CustomDomains` stores up to 256 custom entries, caps config at 64 KiB, writes atomically.
- Offline: no telemetry, no remote domain fetch.

## 3. Issues found

| ID | Mod | Severity | Issue | Status in unified mod |
|---|---|---|---|---|
| A1 | AnarchyMod | Medium | README promises 9b9t.com/9b9t.org exceptions but `Domains.DOMAINS` did not include them | Fixed: added to `DomainAllowlist` built-ins |
| A2 | AnarchyMod | Low | Blacklist UI only exists for MC 1.21.11 | Not ported; custom domains go into the unified config file |
| E1 | ExploitPreventer | Medium | `ConfigManager` opens `FileReader` without closing it (resource leak) | Not carried over; unified config uses `Files.readString` |
| E2 | ExploitPreventer | Medium | `InternalModule.isEnabled()` calls `getAsBoolean()` on unvalidated JSON, can throw on malformed config | Not carried over; unified settings validated and clamped |
| E3 | ExploitPreventer | Medium | `Utils.isLocalAddress` uses `InetAddress.getByName`, only checks one address (multi-A / DNS-rebinding bypass) | Unified uses OpSec `LocalAddressUtil` with `getAllByName` |
| E4 | ExploitPreventer | Low | Extra build dependencies (OpenSesame, API subproject) | Not carried over; only MixinSquared kept for Meteor Fix |
| E5 | ExploitPreventer | Info | `HttpUtilMixin` opens a socket to the target before throwing (mirrors vanilla/JDK behavior) | Same tradeoff retained in OpSec `HttpUtilMixin`; documented |
| O1 | OpSec | High (privacy) | Startup `UpdateChecker` and `JarIntegrityChecker` make outbound GitHub calls (version, IP) | Removed |
| O2 | OpSec | High | Account manager stores access/refresh tokens in plaintext JSON without restrictive permissions | Bounded load/import, owner-only POSIX perms where supported; plaintext storage documented |
| O3 | OpSec | Medium | Token refresh form body did not URL-encode `refresh_token`/`client_id` | Fixed with `URLEncoder` |
| O4 | OpSec | Medium | `SecurityConfig.save()` had no fallback when `ATOMIC_MOVE` is unsupported | Fixed with `AtomicMoveNotSupportedException` fallback |
| O5 | OpSec | Low | Ships a global `assets/minecraft/texts/splashes.txt` override | Removed |
| O6 | OpSec | Info | `HttpUtilMixin` deliberately contacts a blocked local/proxy target to mirror vanilla behavior | Kept for anti-fingerprinting; documented |
| O7 | OpSec | Info | Config/UI compatibility branches reference ExploitPreventer / No Chat Reports / No Prying Eyes | Left inert (conflict declared); default behavior unchanged |
| N1 | No-Chat-Restrictions | Medium | Config loader merges raw JSON entries into defaults without type validation and throws RuntimeException on corrupted input | Not carried over; unified settings validated and fail safe |
| N2 | No-Chat-Restrictions | Medium | `WrappedUserProperties.of` discards all custom properties (`Map.of()`) | Not carried over as-is; telemetry/name-ban features only |
| N3 | No-Chat-Restrictions | Low | Profanity filter toggle | Not ported (no stable portable API in verified target) |
| N4 | NCR Forge/NeoForge | Info | Target MC 26.4 / Java 25 only | Out of scope; unified is Fabric (OpSec/EP/AnarchyMod are Fabric) |

No malicious code, obfuscation, backdoors, dynamic code execution, unsafe deserialization or
credential exfiltration was found in the four mods. External endpoints found:
`api.github.com` (OpSec update/integrity, removed), Microsoft/Minecraft Services auth
endpoints (OpSec account manager, required for login/refresh).

### Threat-model notes for client-side mods
- The Minecraft server is untrusted. Server packets must never set permissions, config,
  whitelist state or bypass protection; the unified mod reads decisions only from local
  config, and `PermissionService` never accepts network input.
- The local user is the configuration authority.
- No automatic destructive punishments exist. Blocking is limited to rejecting the single
  offending packet/request and is configurable (`abuseBlockingEnabled`,
  `packetRateLimitEnabled`).

## 4. Feature inventory and merge decisions

| Feature | Source | Decision | Where in unified mod |
|---|---|---|---|
| Translation/keybind resolution protection | EP + OpSec | Retained (OpSec implementation, strongest: fallback handling, atomic rebuild, per-mod whitelist) | `exploit_prevention/TranslationProtectionHandler`, mixins `TranslatableContentsMixin`, `KeybindContentsMixin`, etc. |
| Local resource-pack URL block | EP + OpSec | Retained (OpSec: all DNS addresses checked) | `mixin/client/HttpUtilMixin`, `utilities/LocalAddressUtil` |
| Pack cache isolation | EP + OpSec | Retained | `mixin/client/DownloadQueueMixin`, `LegacyDownloadedPackSourceMixin` |
| Mod whitelist / per-mod allow | EP + OpSec | Retained (OpSec registry + new `PermissionService`) | `permissions/ModRegistry`, `permissions/PermissionService` |
| Brand spoofing | OpSec | Retained | `mixin/client/ClientBrandRetrieverMixin`, `mixin/client/ClientConnectionMixin` |
| Channel spoofing/filtering | OpSec | Retained + identifier validation | `mixin/client/ClientConnectionMixin`, `network/NetworkGuard` |
| Known-pack filtering | OpSec | Retained | `permissions/ModRegistry`, `mixin/client/KnownPacksManagerMixin` |
| Shader override stripping | OpSec | Retained | `exploit_prevention/ShaderStripTracker` + pack mixins |
| Server pack strip / bypass | OpSec | Retained | `exploit_prevention/PackStripHandler`, `PackStripOverlay`, `LangOnlyPackResources` |
| Key resolution alerting/logging | OpSec | Retained + centralized logger | `monitoring/PrivacyLogger`, `monitoring/SecurityLogger` |
| Meteor fix | OpSec | Retained | `mixin/MeteorMixinCanceller` |
| Chat signing control | OpSec (NCR-style) + NCR | Retained | `mixin/client/ServerboundChatPacketMixin`, `ClientPacketListenerMixin`, `ChatOptionsScreenMixin` |
| Telemetry blocking | OpSec + NCR | Retained | `mixin/client/YggdrasilUserApiServiceMixin` |
| Name-ban bypass | NCR | Retained | `mixin/client/NameBanMixin`, `SecuritySettings.bypassNameBan` |
| Profanity-filter toggle | NCR | Removed (documented): no portable API in verified target | - |
| Account manager (tokens/login) | OpSec | Retained and hardened | `authentication/*` |
| Debug command | OpSec | Retained, disabled by default | `core/command/SecurityCommand` |
| Offline server allowlist | AnarchyMod | Retained + fixed 9b9t entries | `server_access/DomainAllowlist`, `mixin/client/BlockedServersMixin` |
| AnarchyMod Blacklist GUI | AnarchyMod | Removed (version-specific UI); config entries retained | `SecuritySettings.customDomains` |
| Update check / jar integrity | OpSec | Removed: unnecessary outbound network calls | - |
| Splash text override | OpSec | Removed: unnecessary global resource override | - |
| ExploitPreventer API module | EP | Removed: no external consumers in unified mod | - |

## 5. Security improvements in the unified mod

- Central `SecurityManager` with module registry and one policy for blocking vs log-only.
- `InputValidator`: strict identifier/hostname validation, DNS-safe canonicalization, string
  and length limits, fail-closed on null/invalid.
- `NetworkGuard`: bounded token-bucket inbound packet rate limit and channel validation;
  malformed channel IDs are rejected and logged.
- `AbuseTracker`: bounded repeated-violation tracking; configurable LOG_ONLY or BLOCK; no
  automatic punishment.
- `PermissionService`: single default-deny authorization function for whitelist modes.
- `SecurityLogger`: severity levels, ISO timestamps, message length cap, redaction of bearer
  tokens, access/refresh/session tokens, passwords and secrets.
- Unified config: size/type validation, clamping of numeric limits (packet rate 100-1,000,000),
  canonicalization and cap of custom domains, atomic save with fallback, corrupt config falls
  back to safe defaults.
- Account hardening: bounded load/import, URL-encoded OAuth form body, best-effort owner-only
  file permissions, atomic writes.

## 6. Verification performed

| Check | Result |
|---|---|
| Baseline OpSec 1.21.11 build in temp copy | PASS (built jar) |
| Unified mod compile `:1.21.11:compileJava` | PASS |
| Unified mod full build `:1.21.11:build` | PASS - `antimojangplus-fabric-1.21.11+v1.0.0.jar` (515,208 bytes) |
| Standalone security-core tests (`tests/run-tests.sh`) | 77 passed, 0 failed |
| Materialized mixin config check | Verified in final build check |
| In-game integration / runtime tests | NOT PERFORMED - no Minecraft client run in this environment |
| Other MC version targets | NOT PERFORMED - only 1.21.11 configured/verified |
| Static analysis tool (SpotBugs/CodeQL) | NOT PERFORMED - no tool installed; manual review only |

## 7. Files and dependencies

### Created (new unified mod)
- `AntiMojangPlus/` with `src/core`, `core/config`, `core/security`, `core/command`,
  `exploit_prevention`, `network`, `authentication`, `permissions`, `monitoring`,
  `server_access`, `utilities`, `mixin`, `tests`, `docs`, `config`, `logs`.

### Modified (only inside the new copy)
- Package/class rename `aurick.opsec.mod.*` -> `com.antimojangplus.*`.
- `SecuritySettings`, `SecurityConfig`, `ModRegistry`, `PacketProcessorMixin`,
  `ClientPacketListenerMixin`, `AccountManager`, `SessionAccount`, `JoinMultiplayerScreenMixin`,
  `SecurityConfigScreen`, `AntiMojangPlusClient`, `fabric.mod.json`, `build.gradle`,
  `antimojangplus.client.mixins.json`, `gradle.properties`.

### Removed (only from the new copy)
- `UpdateChecker`, `JarIntegrityChecker`, `UpdateScreen`, `TamperWarningScreen`,
  `TitleScreenMixin`, `assets/minecraft/texts/splashes.txt`.

### Original folders
- `AnarchyMod/`, `ExploitPreventer-master/`, `No-Chat-Restrictions/`, `OpSec/` were left
  unchanged (verified by not writing to them).

### Dependencies retained
- Fabric Loader, Fabric API, Minecraft (as before).
- MixinSquared (`mixinsquared-fabric`) for Meteor Fix.
- Gson (bundled with Minecraft), LWJGL TinyFileDialogs (for account import/export dialog,
  already provided by Minecraft/LWJGL), ModMenu optional integration.

### Dependencies removed
- OpenSesame and the ExploitPreventer `:api` subproject.
