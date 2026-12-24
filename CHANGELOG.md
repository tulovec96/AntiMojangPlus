# Changelog

## 1.0.2 — 2026-12-24

Implements the main body of `docs/IMPROVEMENT_PLAN.md` (phases 0–4). Items that still need
runtime testing or heavier infrastructure are listed at the end of the plan and in the
1.0.2 status section there.

### Security and network
- New pure policy core (`core/policy`) shared by runtime guards and tests: full
  IPv4/IPv6 reserved-range checks (IPv4-mapped IPv6, CGNAT, multicast, NAT64),
  resource-pack URL scheme allowlist (http/https), DNS answer checks with a TTL cache,
  chat component and translation key length limits, adaptive rate limiting,
  local rules file parser (`config/antimojangplus-rules.json`) and redaction helpers.
- Per-packet-type burst/refill limits, per-channel rate limits, packet size caps,
  channel allow/deny lists per server profile, and redacted audit lines with module,
  rule and reason.
- Startup self-test (mixin checks, config schema, rate limiter, allowlist, DNS cache,
  address policy), safe mode after an unclean shutdown, and `/amp panic` / `/amp status`.
- Optional server pack font stripping (default off).

### Config
- Config schema v2 with step-by-step migration from v1, validation and clamping,
  invalid-file quarantine, size caps, rotating backups (`.bak.1`–`.bak.3`), restore,
  export/import, live reload and recently-changed key list.
- Removed dead fields `skippedUpdateVersion` and `tamperWarningDismissed`;
  kept `alertHintShown`.
- Per-server profiles with host matching and channel lists, three presets
  (Balanced, Max Privacy, Compatibility) with a diff preview, and risk warnings
  with one-click fixes.

### Settings UI
- Tabs for Network, Servers, Dashboard and Tools in addition to Protection,
  Whitelist, Misc and Accounts. All file-only settings are now editable.
- Dashboard with counters, warnings, self-test report, conflict list, recent changes,
  panic toggle and safe-mode exit.
- Log viewer with level/category filters, copy and clear; redacted diagnostics copy.
- Host and channel rule tester, custom domain editor, profile editor, preset preview,
  confirmation screens for reset / clear accounts / allow-all / restore backup.
- First-run setup wizard, plain-text token warning with open-folder and clear-all
  buttons, session health summary, copy accounts JSON, and 30-second clipboard clear
  for copied secrets.

### Tests, CI and docs
- Standalone policy tests expanded to 484 checks; jar validator for all 13 jars;
  style check; generated version table; PR CI workflow; release workflow with pinned
  action SHAs, version/changelog check, matrix build of all 13 targets, jar count and
  content validation, `SHA256SUMS.txt`, release notes from this file, draft option and
  Modrinth dry-run/publish step (skips publish when secrets are missing).
- Default config regenerated with schema v2; local rules example added.
- Added `SECURITY.md`, `CONTRIBUTING.md`, `docs/TESTING.md`, `docs/TRANSLATIONS.md`,
  `docs/KEYCHAIN_DECISION.md` and `THIRD_PARTY_NOTICES.md`.
- All security language files have the same key set (new strings fall back to English
  in non-English locales; see `docs/TRANSLATIONS.md`).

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
