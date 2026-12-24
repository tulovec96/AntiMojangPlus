# Architecture - AntiMojangPlus Mod

## Layers

```
com.antimojangplus
├── AntiMojangPlus, AntiMojangPlusClient   entrypoints, constants, bounded async logger
├── core/
│   ├── config/      SecurityConfig, SecuritySettings, SecurityConfigScreen, constants, lang UI
│   ├── command/     SecurityCommand (/antimojangplus, off by default)
│   └── security/    SecurityManager, SecurityModule, SecurityDecision (central policy)
├── exploit_prevention/
│   ├── TranslationProtectionHandler, ClientSpoofer, ResourcePackGuard
│   ├── PackStripHandler, PackStripOverlay, LangOnlyPackResources, ShaderStripTracker
│   └── SecurityComponentCodec, SecurityFromPacketAccess
├── network/         RateLimiter, NetworkGuard (packet rate limit, channel validation)
├── authentication/  Account, AccountManager, SessionAccount, CrackedAccount
├── permissions/     ModRegistry, ModIdResolver, PermissionService
├── monitoring/      SecurityLogger, PrivacyLogger, AbuseTracker, PacketContext, TrackPackDetector
├── server_access/   DomainAllowlist (offline server allowlist)
├── utilities/       InputValidator, LocalAddressUtil, KeybindDefaults, lang/SecurityLang
└── mixin/           vanilla/Fabric hooks + MeteorMixinCanceller
```

## Central decision flow

1. **Configuration** (`SecurityConfig`) loads and validates `config/antimojangplus.json`,
   clamps numeric limits, canonicalizes custom domains, and calls `applySecurityState()`.
2. **SecurityManager** receives module on/off state and the abuse-blocking policy. All code
   paths query `isModuleEnabled(module)` (fail-secure default: enabled).
3. **NetworkGuard** validates identifiers and applies the token-bucket rate limit on the
   inbound packet handle path. Failures are recorded with `SecurityManager.reportViolation`,
   which updates `AbuseTracker` and writes a redacted `SecurityLogger` entry.
4. **PermissionService** is the single authorization function for mod content. It is
   default-deny and only reads local whitelist state. `ModRegistry` delegates to it.
5. **SecurityLogger** formats `[timestamp] [LEVEL] [category] message` and redacts secrets.

## Internal API

- `SecurityManager.getInstance().isModuleEnabled(SecurityModule)`
- `SecurityManager.getInstance().reportViolation(module, subject, detail)`
- `PermissionService.isModAllowed(mode, hasChannels, customListed, inDependencyClosure)`
- `NetworkGuard.allowInboundPacket(packetName)`, `NetworkGuard.isValidChannel(ns, path)`
- `InputValidator` static validators (fail closed)
- `DomainAllowlist.contains(host)`, `setCustomDomains(collection)`

## Configuration

One file: `config/antimojangplus.json` (Fabric config directory). Default reference copy in
`config/security_config/antimojangplus.default.json`.

Sensitive defaults:
- `debugCommand: false`
- `disableTelemetry: true`
- `abuseBlockingEnabled: true` (blocking only drops the offending request; set false to log only)
- `whitelistMode: AUTO`

## Data limits

- Packet rate limiter keys: 256; violation tracker subjects: 512.
- Custom domains: 256 entries, validated hostnames only.
- Account file: max 1 MiB on load; import max 64 KiB / 100 accounts.
- Log message: max 1024 chars after redaction.
- Async log queue: 1024 entries, discard policy (no unbounded growth).


## 1.0.2 layers (pure policy core)

```
core/policy/   no Minecraft imports, compiled by tests/run-tests.sh
  PolicyLimits, IpAddressPolicy, UrlPolicy, DnsAnswerCache, ComponentPolicy,
  Redactor, InputSanitizer, AuditLog, SecurityMetrics, AdaptiveLimiter,
  ServerProfile(s), SettingsPresets, RiskWarnings, LocalRules, RuleTester,
  DiagnosticsReport, StartupGuard, RotatingFileLog, ConfigBackups, ConfigDiff
core/config/   SecuritySettings (schema v2), ConfigCodec, SettingsSnapshot,
               SecurityConfig (base + effective + snapshot), CompatChecker,
               settings screens and helper screens
core/security/ SecurityManager (pause/panic, metrics), SafeModeState, SelfTest
```

Hot paths read `SecurityConfig.getInstance().getSnapshot()` (immutable) instead of
mutable settings. The settings screen edits the base settings; the runtime uses base
plus the active server profile (`getEffectiveSettings()`). Local rules file and
backups are local-only; diagnostics output is passed through `DiagnosticsReport`.
