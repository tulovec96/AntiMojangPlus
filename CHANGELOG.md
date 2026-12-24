# Changelog

## 1.0.1 — 2026-12-24

- Added `allowAllBlockedServers` (default `true`). The blocked-server check now lets
  every server through while the module is enabled. Set it to `false` to return to the
  built-in and custom domain allowlist only.


## 1.0.0 - Unified merge

### Merged from
- ExploitPreventer 1.3.0 (translation filter, local HTTP block, pack cache isolation)
- OpSec Community Edition 1.1.7.7 (anti-fingerprinting, channel/known-pack filtering,
  shader strip, pack strip, chat signing, telemetry, account manager)
- No-Chat-Restrictions (name-ban gate, telemetry/chat flags model)
- AnarchyMod 1.6.0-9b9t-manager (offline server domain allowlist)

### Added
- Unified package `com.antimojangplus` and mod id `antimojangplus`.
- Central `SecurityManager`, `SecurityModule`, `SecurityDecision`, `PermissionService`.
- `InputValidator` for identifiers, hostnames and display strings.
- `RateLimiter` and `NetworkGuard` with configurable inbound packet rate limiting and
  channel identifier validation.
- `AbuseTracker` for repeated-violation tracking with LOG_ONLY/BLOCK policy.
- `SecurityLogger` with severity levels and token/password redaction.
- `BlockedServersMixin` + `DomainAllowlist` (offline server allowlist).
- `NameBanMixin` (NCR-derived name-ban gate).
- Single unified config file `config/antimojangplus.json`.

### Changed
- Consolidated configuration into one file: `customDomains`, `bypassNameBan`,
  `packetRateLimitEnabled`, `maxPacketsPerSecond`, `abuseBlockingEnabled` added.
- Config save now falls back to a non-atomic move when atomic move is unsupported.
- Account import/load are size and count bounded.
- Account token file gets best-effort owner-only POSIX permissions.
- Account refresh form body is URL-encoded.
- Added 9b9t.com / 9b9t.org built-in allowlist entries documented by AnarchyMod but
  missing from its source.

### Removed
- Startup GitHub update check and jar-integrity check (OpSec): unnecessary outbound
  network calls and external dependency.
- Vanilla splash-text override resource asset.
- Original mod dependencies (ExploitPreventer API module, OpenSesame, MixinSquared kept
  only for Meteor Fix) and separate config files.
- Profanity-filter toggle (NCR): not portable to the verified target.
- Original AnarchyMod Blacklist UI: replaced by config file entries (UI is version-specific).

### Fixed (source issues found during audit)
- ExploitPreventer `ConfigManager` unclosed reader and unsafe boolean coercion.
- ExploitPreventer `Utils.isLocalAddress` resolved only one DNS address.
- AnarchyMod README/source mismatch for 9b9t domains.
- NCR config parsing could crash on malformed JSON types.
- Account token file permissions and unbounded import.
