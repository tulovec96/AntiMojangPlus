# AntiMojangPlus Improvement Plan

Status: draft plan  
Date: 2026-12-24  
Baseline: version `1.0.1`, 13 Minecraft targets (`1.20.1` – `26.4`), 81 unit tests, GitHub release workflow with 13 jars.

This document lists the work that would make AntiMojangPlus much stronger: more
protections, a full settings UI, real runtime tests, safer defaults, better docs and a
cleaner release process.

---

## 1. Goals and non-goals

### Goals

1. Keep the client safe against hostile servers without breaking normal gameplay.
2. Make every protection easy to see, test and configure.
3. Prove each release works at runtime, not only that it compiles.
4. Keep all decisions local. No analytics, no update pings, no remote config.
5. Ship clear docs, screenshots and release notes with every tag.

### Non-goals

- No server-side changes. The mod is client-side only.
- No cheating features, no combat or movement changes, no server rule bypasses beyond
  the existing configurable server blocklist option.
- No remote telemetry, crash reporting or usage tracking.
- No custom cryptography. Use platform APIs and proven libraries only.

### Design rules for every new feature

- **Default safe:** new protections default to on when they do not break vanilla play.
- **Fail closed:** invalid input, missing config and bad packets never grant permission.
- **Local only:** the server can never change config, permissions or allowlists.
- **Explainable:** every block shows a reason in the UI and log.
- **Reversible:** add a config version and migration for every setting change.

---

## 2. Current baseline (v1.0.1)

| Area | Status today | Main gap |
|---|---|---|
| Versions | 13 Stonecutter targets compile in CI | No runtime boot test on any target |
| Tests | 81 pure Java tests (validators, rate limiter, abuse tracker, allowlist, permissions) | Config, mixins and UI are untested |
| Config | One JSON file with validation, clamping and atomic save | Many options are file-only; no schema version |
| UI | Settings screen covers 18 options, account manager, `/antimojangplus` debug command | 6 settings are file-only; no profiles, dashboard, search or log viewer |
| Security | Translation/keybind blocks, local URL block, cache isolation, shader and pack strip, channel and known-pack filters, rate limit, violation tracking | No packet size/depth caps, no per-server profiles, no self-test |
| Server access | `allowAllBlockedServers` (default on) and domain allowlist | No UI for domains or the allow-all switch |
| Privacy | Chat signing, telemetry block, name-ban bypass, brand spoof | Tokens stored as plain text, no warning flow |
| Release | Tag `v*` runs tests, builds all jars, publishes GitHub release | No checksums, no Modrinth publish, no draft check, actions not pinned |
| Docs | README, changelog, audit, architecture, Modrinth text | `docs/MODRINTH.md` is out of date (says 1.21.11 only) |

### Known cleanup items

- Remove dead config fields left over from removed OpSec features:
  `skippedUpdateVersion`, `tamperWarningDismissed` (migrate old files).
  Keep `alertHintShown`: it is used by `TranslationProtectionHandler` for the one-time hint.
- `docs/MODRINTH.md`, `docs/AUDIT_REPORT.md` and `docs/ARCHITECTURE.md` need a consistency pass.
- Six settings are file-only: `bypassNameBan`, `allowAllBlockedServers`, `customDomains`,
  `packetRateLimitEnabled`, `maxPacketsPerSecond`, `abuseBlockingEnabled`.
- `SecuritySettings.setAllowAllBlockedServers` has no caller yet (reserved for UI).

---

## 3. Priority and effort scale

| Tag | Meaning |
|---|---|
| **P0** | Must do before calling the mod stable. Blocks trust or breaks users. |
| **P1** | High value. Do in the next one or two releases. |
| **P2** | Important polish and coverage. |
| **P3** | Nice to have, long-term or optional. |

| Effort | Meaning |
|---|---|
| **S** | Under half a day |
| **M** | 1–3 days |
| **L** | 4–10 days |
| **XL** | More than 10 days or needs new infrastructure |

---

## 4. Roadmap overview

| Phase | Name | Main outcome | Target |
|---|---|---|---|
| 0 | Stabilize | Runtime smoke tests, config schema, docs fixed, CI checks | Release `1.0.2` |
| 1 | Control center | Full settings UI, profiles, dashboard, log viewer, self-test | Release `1.1.0` |
| 2 | Hardening | More protections, per-server rules, account safety, tests | Release `1.2.0` |
| 3 | Distribution | Modrinth publish, checksums, PR CI, localization, accessibility | Release `1.3.0` |
| 4 | Long-term | Automated client tests, safe mode, plugin-quality docs and API | Later |

---

## 5. Detailed backlog

### 5.1 Security and exploit prevention (SEC)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| SEC-01 | P0 | M | Stricter app-level packet size and NBT depth caps beyond vanilla/Netty limits, with explicit constants and config bounds | Oversized or deeply nested packets are dropped and logged; tests cover limits |
| SEC-02 | P0 | M | Startup self-test: check mixins applied and config valid, show result | Startup log and UI show pass/fail per module |
| SEC-03 | P1 | M | Resource-pack URL scheme allowlist (`http`, `https` only by default) | `file:`, `ftp:`, `jar:`, `data:` and other schemes are blocked |
| SEC-04 | P1 | M | Full address range checks: IPv4-mapped IPv6, CGNAT, multicast, link-local, broadcast, reserved | Unit tests cover every range and hostname form |
| SEC-05 | P1 | M | DNS answer check on every redirect hop, with short TTL cache | Redirect to a private address is always blocked |
| SEC-06 | P1 | M | Chat component and translation key length limits before decode | Huge keys or arguments are rejected without freeze |
| SEC-07 | P1 | M | Per-server protection profiles (rules per host) | Changing servers applies its profile; fallback to global |
| SEC-08 | P1 | S | Inline hostname rule tester in server-access settings, shared with the profile editor | Shows which rule would match and why |
| SEC-09 | P2 | M | Command suggestion and chat tab-completion probe filter | Server-sent completion probes do not reveal mod commands |
| SEC-10 | P2 | M | Scoreboard, team and title packet length/format validation | Malformed or huge scoreboard data is rejected safely |
| SEC-11 | P2 | M | Evaluate filtering server-pack custom fonts and glyphs used as probes (default off; can break custom pack visuals) | Tradeoff documented; opt-in filter has tests and a clear warning |
| SEC-12 | P2 | M | Known-pack whitelist UI with dependency closure preview | User sees exactly which mods are exposed and can toggle per mod |
| SEC-13 | P2 | S | Log every block with module, rule and short reason; no secrets | Log line format is stable and covered by tests |
| SEC-14 | P3 | L | Optional declarative rules file for advanced users (local data only, no code execution, no remote fetch) | Strict parser loads local data, rejects unknown fields and can be disabled |

### 5.2 Network protection (NET)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| NET-01 | P0 | M | Per-channel rate limit in addition to per-packet-type limit | Burst on one custom channel is capped separately |
| NET-02 | P1 | S | Configurable burst size and refill rate in the UI | Values clamped and saved; tests cover edge values |
| NET-03 | P1 | M | Adaptive limiter: if one packet type drops more than N packets/sec, raise the log level and drop only that type; reset after 60s quiet | Flood test shows bounded memory and CPU, no global block, and clean recovery |
| NET-04 | P1 | S | Packet drop counters shown on the dashboard | Counters survive until reset and update live |
| NET-05 | P2 | S | Channel allowlist and denylist per server profile | Rule order and conflicts are tested |
| NET-06 | P2 | S | Validate all identifier namespaces and paths before use, not only on decode | Malformed identifiers never reach mod code |
| NET-07 | P2 | M | Safe handling for proxy environment variables and redirect chains | Proxy URLs pass through the same local-address checks |
| NET-08 | P3 | S | Export anonymized local counters for bug reports | Export contains counts only, no hosts or tokens |

### 5.3 Privacy and accounts (PRIV)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| PRIV-01 | P0 | M | First-run warning that tokens are stored in plain text, with "open folder" and "clear all" buttons | User sees the warning once; clearing removes the file |
| PRIV-02 | P1 | M | Optional OS keychain storage behind a setting; first choose one library or native command path for Windows Credential Manager, macOS Keychain and libsecret | Written dependency decision; tokens move out of JSON; JSON fallback documented |
| PRIV-03 | P1 | S | Clipboard auto-clear after account export or token copy | Clipboard clears after 30 seconds if unchanged |
| PRIV-04 | P1 | S | Token redaction test suite for every log and error path | Tests feed fake tokens and assert no output contains them |
| PRIV-05 | P1 | M | Session health screen: token expiry, refresh status, last error | Refresh failures show a clear action, not a stack trace |
| PRIV-06 | P2 | M | Multiple account profiles with a safe switch flow | Account switch never leaks old tokens to logs |
| PRIV-07 | P2 | S | "Sign out everywhere": clear all local accounts and open the official Microsoft account page (no automatic remote revoke claim) | Local files removed; official link shown; test covers cleanup |
| PRIV-08 | P3 | M | Token field masking in account and diagnostics UI (a mod cannot block OS screenshots) | Tokens hidden by default; reveal requires a click; diagnostics never include them |

### 5.4 Config and settings UX (CFG)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| CFG-01 | P0 | M | Add config `schemaVersion` and step-by-step migrations | Old configs load, migrate and save without data loss |
| CFG-02 | P0 | S | Remove dead fields (`skippedUpdateVersion`, `tamperWarningDismissed`); keep `alertHintShown` | Removed fields migrate out and are no longer written; one-time hint still works |
| CFG-03 | P1 | M | Expose all six file-only settings in the UI: `bypassNameBan`, `allowAllBlockedServers`, domains, rate limit (two keys) and abuse policy | None of the six file-only settings remain |
| CFG-04 | P1 | M | Settings screen redesign: tabs, search, tooltips, per-section reset | All settings reachable in under 3 clicks |
| CFG-05 | P1 | M | Presets: Balanced, Max Privacy, Compatibility, Custom | Applying a preset shows a diff before saving |
| CFG-06 | P1 | S | Export and import config with validation and preview | Bad files are rejected; valid files apply atomically |
| CFG-07 | P1 | S | Config backup on save (keep last N backups) and restore button | Backups capped in count and size |
| CFG-08 | P1 | S | Reset all settings to defaults with confirmation | Config returns to documented defaults |
| CFG-09 | P1 | S | Warn on unsafe combinations: allow-all blocklist bypass on, spoof off, chat signing off, debug command on | Non-blocking warnings list the active risk and a one-click fix |
| CFG-10 | P1 | M | Per-server profiles editor with copy and delete | Profile matches host rules and falls back cleanly |
| CFG-11 | P2 | S | Onboarding wizard for first launch (3–4 steps) | New users finish setup with sensible defaults |
| CFG-12 | P2 | S | Live config reload from file without restart (optional toggle) | Manual reload button works; invalid file keeps old config |
| CFG-13 | P2 | S | Recently changed settings list | Shows current version vs last saved session |
| CFG-14 | P3 | S | Keybind to open settings and a panic key to pause all protections | Toggles state, shows toast, and does not edit config |
| CFG-15 | P0 | S | Explicit warning and confirmation when `allowAllBlockedServers` is on, plus a one-click switch to allowlist-only mode | User confirms before enabling; warning says Mojang's blocklist is off |

### 5.5 Dashboard, logs and diagnostics (UI)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| UI-01 | P1 | M | Protection dashboard: active modules, blocks today, last events | Screen loads without blocking the game thread |
| UI-02 | P1 | M | In-game log viewer with level/category filters and copy button | Redacted lines only; viewer has a clear log |
| UI-03 | P1 | S | "Check my exposure" self-test button: runs local checks and shows a report | Report lists active protections and warnings |
| UI-04 | P1 | S | Status/conflict screen: warn if original four mods are installed | Clear message with conflict list |
| UI-05 | P2 | M | Rotating log files with size cap and retention setting | Old logs rotate and delete; disk use is bounded |
| UI-06 | P2 | S | Redacted diagnostics export and bug-report report page (config summary + recent logs + jar versions) | Export contains no tokens, hosts or IPs and can be copied from the UI |
| UI-07 | P2 | S | Toast and alert preferences per category | Users can silence noisy alerts per module |
| UI-08 | P3 | S | Simple charts for blocked packets over the last hour | Charts use local counters only |

### 5.6 Compatibility and platform (COMPAT)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| COMPAT-01 | P0 | S | Runtime smoke test on every target (launch, menu, world join) | Checklist or automation covers all 13 versions |
| COMPAT-02 | P1 | S | Version compatibility table in UI and README generated from builds | Table lists exact MC, Java and jar name |
| COMPAT-03 | P1 | S | Mod conflict detection for known mods beyond the original four | Conflicts come from a small local list with file evidence |
| COMPAT-04 | P2 | M | Mod Menu integration polish (badges, categories, config button location) | Works with and without Mod Menu installed |
| COMPAT-05 | P2 | S | Check Fabric API and Loader minimum versions and warn clearly | Old environments get a helpful message, not a crash |
| COMPAT-06 | P3 | M | Evaluate Quilt and NeoForge support | Decision documented with cost and maintenance impact |

### 5.7 Architecture and code quality (ARCH)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| ARCH-01 | P1 | M | Separate pure policy code from Minecraft-dependent code via clear package rules | Tests compile policy classes without Minecraft jars |
| ARCH-02 | P1 | M | Immutable settings snapshot for hot paths (packet filter, URL guard) | No shared mutable state is read on packet threads |
| ARCH-03 | P1 | S | Add Checkstyle or Spotless and a `check` task to CI | Style check runs on every push and PR |
| ARCH-04 | P1 | M | Add SpotBugs/Error Prone where compatible, with a baseline | No new high-severity findings in changed code |
| ARCH-05 | P2 | M | Split large mixins into small helpers with single purpose | Each mixin has one injected method and a comment |
| ARCH-06 | P2 | S | Remove unused classes/methods and document retained stubs (`KnownPacks`, payload types) | No dead code warnings in build |
| ARCH-07 | P2 | S | Add package-level docs and KDoc for public helpers | New developer can follow decision flow from docs |
| ARCH-08 | P2 | S | Central message key system for UI strings (no hard-coded English) | UI screens use the lang keys only |
| ARCH-09 | P3 | M | Public extension API for local modules (opt-in, no remote loading) | API documented and versioned; safe by default |

### 5.8 Tests and QA (TEST)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| TEST-01 | P0 | M | Config tests: defaults, bad JSON, clamping, migrations, save/load round trip | Every config key has at least one test |
| TEST-02 | P0 | S | Built jar validation test for all 13 jars: metadata, mixin classes in jar, license, icon, no dev files | CI runs it before publish and fails on any mismatch |
| TEST-04 | P1 | M | Expand validator tests with fuzz/property cases (hostnames, IDs, URLs, limits) | Thousands of generated inputs run without crash or leak |
| TEST-05 | P1 | M | Rate limiter and abuse tracker tests for time, burst, eviction and caps | Deterministic clock tests cover boundaries |
| TEST-06 | P1 | M | Security logger redaction tests for tokens, passwords, headers and URLs | Secret-shaped strings never appear in output |
| TEST-08 | P2 | L | Automated client test harness: Xvfb virtual display, software OpenGL, local Fabric test server, CI time budget and account setup decided first | At least three targets run in CI nightly |
| TEST-09 | P2 | M | Manual test checklist per feature with expected log lines | Checklist lives in `docs/TESTING.md` |
| TEST-10 | P3 | M | Coverage report for pure core classes with a minimum threshold | CI shows coverage trend; core stays above threshold |

### 5.9 CI, release and supply chain (CI)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| CI-01 | P0 | S | Add `SHA256SUMS.txt` to each release | Every asset has a matching hash |
| CI-02 | P0 | S | Pin all GitHub Actions by commit SHA and update with Dependabot | No floating tags in workflows |
| CI-03 | P0 | S | Verify collected jar count equals 13 before publish | Workflow fails if any jar is missing |
| CI-04 | P1 | M | PR/push CI workflow: tests, style check, build one fast target, validate jars | Every PR gets a clear pass/fail |
| CI-05 | P1 | M | Split `buildAll` into a version matrix job with shared cache | Wall time drops and one version failure is visible |
| CI-06 | P1 | S | Retry only network/plugin download errors, not compile errors | Build retries do not hide real failures |
| CI-07 | P1 | S | Release draft with artifact review step, then publish | Maintainer can check assets before release goes live |
| CI-08 | P1 | S | Changelog check: tag version matches `mod_version` and changelog entry exists | Wrong version tag fails fast |
| CI-09 | P2 | M | Add release notes from `CHANGELOG.md` section instead of only commit text | Release body shows curated notes |
| CI-10 | P2 | S | Add Java dependency locking or verification metadata | Dependency changes are reviewable in diffs |
| CI-11 | P2 | M | Modrinth publish job (dry run by default, real publish on release); prerequisites: `MODRINTH_TOKEN` secret, project ID, game-version mapping for all 13 targets | Dry run passes and real publish uploads version, game versions, changelog and files |
| CI-12 | P3 | M | Artifact attestations or signed releases | Release page shows verification info |

### 5.10 Performance (PERF)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| PERF-01 | P1 | S | Startup timing log for mod init and config apply | Number is recorded in tests and release notes |
| PERF-02 | P1 | S | Cache whitelist/mod lookup results instead of rebuilding per packet | Benchmark shows no allocation on cache hit |
| PERF-03 | P2 | S | Bound and expire DNS and rule caches | Caches never grow past configured caps |
| PERF-04 | P2 | S | Add a simple local benchmark script for hot helpers | Results are repeatable and documented |

### 5.11 Docs, community and distribution (DOC)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| DOC-01 | P0 | S | Update `docs/MODRINTH.md` for all 13 versions, Java requirements and new options | Text matches `v1.0.1` features |
| DOC-02 | P0 | S | Add `SECURITY.md` with reporting steps and supported versions | Reporter knows where to send issues privately |
| DOC-03 | P1 | S | Add `CONTRIBUTING.md` with build, test and version-target rules | A new contributor can build and test from it |
| DOC-04 | P1 | S | Update audit report, README and `ARCHITECTURE.md` (`DomainAllowlist.allows`, profiles, test status, new options) | No stale "1.21.11 only" claims or old API names remain |
| DOC-05 | P1 | S | Add screenshots and a short GIF to README and Modrinth text | Images show real UI and match the current version |
| DOC-06 | P1 | S | Issue templates (bug, compatibility, feature) and PR template | Templates ask for version, log and steps |
| DOC-07 | P1 | S | Add `docs/TESTING.md` with manual checklist for all 13 targets | Checklist can be repeated for each release |
| DOC-08 | P2 | S | Add translation guide and fill missing keys in all language files | All listed languages have complete keys |
| DOC-09 | P2 | S | Add FAQ entries for blocked-server bypass, accounts, conflicts and update steps | Common questions have short answers |
| DOC-10 | P2 | S | Add third-party license notice file for bundled dependencies | Licenses match bundled jars |
| DOC-11 | P3 | M | GitHub Discussions or wiki with user guides and rule examples | Community has a clear place for questions |

### 5.12 Accessibility and localization (A11Y)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| A11Y-01 | P1 | S | Keyboard navigation and visible focus on custom screens | All controls work without mouse |
| A11Y-02 | P1 | S | Tooltips and narration labels on icons and toggles | Screen reader reads a clear name and state |
| A11Y-03 | P1 | S | Check contrast in dark and light themes | Text meets readable contrast in both themes |
| A11Y-04 | P2 | M | Add more languages and review existing translations | Native speakers review each file |
| A11Y-05 | P2 | S | Option to reduce motion and disable toasts/sound | Setting takes effect without restart |

### 5.13 Long-term ideas (FUTURE)

| ID | P | Effort | Improvement | Done when |
|---|---|---|---|---|
| FUT-01 | P2 | L | Safe mode: if a crash is tied to the mod, offer startup with protections off | Recovery screen appears once and is testable |
| FUT-03 | P3 | L | Built-in test server harness for reproducible exploit checks | Local checks prove each protection blocks its target |
| FUT-04 | P3 | M | Local rule simulator: test a sample hostname or packet metadata against current rules | Simulator uses the same decision code as the live guards |
| FUT-05 | P3 | M | Profile sync via local file export (no cloud) | Import/export works across devices safely |

---

## 6. Phase plans

### Phase 0 — Stabilize (release `1.0.2`)

**Goal:** remove known gaps and make the release process trustworthy.

Must finish:
- SEC-01, SEC-02, NET-01
- CFG-01, CFG-02, CFG-15
- PRIV-01
- COMPAT-01
- TEST-01, TEST-02
- CI-01, CI-02, CI-03
- DOC-01, DOC-02

Exit criteria:
- Every config key round-trips in tests.
- Each jar passes the mixin and content validation test.
- One manual smoke test result per target is recorded.
- The release page has 13 jars, `SHA256SUMS.txt` and notes.

### Phase 1 — Control center (release `1.1.0`)

**Goal:** users can see and manage everything from the game.

Must finish:
- All CFG P1 items (including CFG-03 and CFG-10), UI-01 to UI-04, SEC-03 to SEC-08
- NET-02 to NET-04
- PRIV-02 to PRIV-05
- ARCH-01, PERF-01, PERF-02
- CI-04 to CI-08
- DOC-03 to DOC-07, A11Y-01 to A11Y-03

Exit criteria:
- No file-only settings.
- Presets, per-server profiles, dashboard, log viewer and self-test work.
- PR CI passes on every push.
- `MODRINTH.md` and README match the release.

### Phase 2 — Hardening (release `1.2.0`)

**Goal:** widen protection coverage and test deeper.

Must finish:
- SEC P2 items, NET P2 items, PRIV-06/07
- CFG-11 to CFG-13, UI-05, UI-06
- TEST-04 to TEST-06, TEST-08, TEST-09, CI-09 to CI-11
- ARCH-03/04/05, DOC-08/09/10

Exit criteria:
- Fuzz tests pass on validators and limits.
- At least three targets run the automated client smoke test.
- Modrinth dry run succeeds; real publish is one click away.

### Phase 3 — Distribution (release `1.3.0`)

**Goal:** make the mod easy to find, install and trust.

Must finish:
- Modrinth publish enabled
- Screenshots and demo GIF on README and Modrinth
- Complete localization pass
- Remaining P2 and selected P3 items

### Phase 4 — Long-term

- Automated client tests across more targets.
- Safe mode and crash recovery.
- Optional local rules system (SEC-14).
- Evaluate other loaders (COMPAT-06) with a written decision.

---

## 7. Test matrix

| Layer | Tool | Runs | Blocks release |
|---|---|---|---|
| Pure core tests | `bash tests/run-tests.sh` | Every push and tag | Yes |
| Config migration tests | JUnit-style standalone tests | Every push and tag | Yes |
| Jar content and mixin checks | Shell or Java script over built jars | Every build | Yes |
| Compile all targets | `./gradlew buildAll` | Tag and nightly | Yes |
| Style/static analysis | Checkstyle/Spotless + SpotBugs | Every push | Warnings first, then errors |
| Client boot smoke | Virtual display + local test server | Nightly and before release | Yes for major releases |
| Manual in-game checklist | `docs/TESTING.md` | Each release | Yes |
| Security checks | CodeQL or dependency review | Weekly | No, but fix high findings before release |

### Manual checklist items (per version)

1. Game reaches title screen with no mixin errors in `latest.log`.
2. Multiplayer screen opens, settings button works, config saves.
3. Join a singleplayer world; no broken chat, no missing textures.
4. Join a local test server; brand, channels and known packs match expectations.
5. Toggle each module and confirm its log line appears or disappears.
6. Enable `allowAllBlockedServers` and confirm a listed test host is allowed;
   set it off and confirm the allowlist rule applies.
7. Export diagnostics/log and confirm no tokens or private hosts appear.

---

## 8. Release checklist

1. `mod_version` matches the tag (`vX.Y.Z`) and CHANGELOG has a section.
2. `bash tests/run-tests.sh` passes.
3. `bash ./gradlew buildAll --no-daemon` passes from a fresh clone.
4. All 13 jars exist and pass content/mixin validation.
5. Jar names include `fabric` and match the version.
6. CI tag workflow is green.
7. Release has 13 jars, `SHA256SUMS.txt`, release name with `Fabric`, and notes.
8. README, Modrinth text and FAQ match the release.
9. Manual smoke result is recorded for the primary targets.
10. No secrets, tokens or local paths are in the repo or logs.

---

## 9. Success metrics

| Metric | Today | Target |
|---|---|---|
| Unit tests | 81 | 200+ |
| Config keys covered by tests | 0 | 100% |
| Targets with runtime smoke test | 0 | 13 |
| Targets proven by automated client test | 0 | 3+ |
| File-only settings | 6 | 0 |
| Release assets verified in CI | Partial | 100% with checksums |
| Time to build all versions in CI | ~3–5 min | Under 4 min |
| High severity audit findings open | 0 | 0 |
| Languages with complete UI keys | Unknown | All shipped languages |

---

## 10. Risks and constraints

| Risk | Impact | Mitigation |
|---|---|---|
| Client mixin changes break one MC version | Crash on one target | Per-target smoke test, runtime check, retry network-only failures |
| Network limits change server behavior | Users cannot join some servers | Defaults stay close to vanilla; every block is logged and configurable |
| Config changes break old files | Lost settings | `schemaVersion`, migrations, backup on save |
| Account storage changes | Token loss | Keep plain JSON fallback; never delete before successful write |
| Third-party stats images fail | Broken README visuals | Keep text fallback; avoid essential info in external images |
| CI Maven outages | Failed release job | Retry only network errors, cache dependencies, clear error message |
| Scope grows too fast | Delays, bugs | Ship in small phases; every feature needs tests, docs and a check |

---

## 11. Suggested first sprint

Do these in order for the next release:

1. CFG-01 and CFG-02: schema version, migrations, remove dead fields.
2. TEST-01, TEST-02: config tests plus built-jar validation in CI.
3. SEC-01 and NET-01: packet size/depth limits and per-channel rate limit.
4. SEC-02 and CFG-15: startup self-test and the allow-all blocked-server warning.
5. CFG-03: expose all settings, including `allowAllBlockedServers`, in the UI.
6. PRIV-01: plain-text token warning with clear-all action.
7. COMPAT-01: runtime smoke test on all 13 targets with a written checklist.
8. CI-01, CI-02, CI-03: checksums, pinned actions and jar count check.
9. DOC-01 to DOC-03: fix Modrinth text, add security and contribution guides.
10. Release `1.0.2` with the new checks and updated changelog.


## Status in 1.0.2

Implemented and covered by the standalone tests, compile matrix or jar validator:

- SEC-01 to SEC-08, SEC-11 to SEC-14 (SEC-09 completion probe filter and SEC-10
  scoreboard/team/title validation are open).
- NET-01 to NET-06, NET-08 (NET-07 proxy env handling is open; redirect chain and
  DNS checks are implemented).
- PRIV-01, PRIV-03 to PRIV-07 (PRIV-02 keychain is documented in
  `docs/KEYCHAIN_DECISION.md` and not implemented; PRIV-08 token masking is open).
- CFG-01 to CFG-13 and CFG-15. CFG-14: `/amp panic` and `/amp status` exist; dedicated
  keybinds are open.
- UI-01 to UI-06 (UI-07 per-category alert prefs and UI-08 charts are open; rotating
  file log exists with fixed constants, no UI retention setting yet).
- COMPAT-02 (generated README table, not in UI), COMPAT-03 (conflict list in
  Dashboard), COMPAT-05 (minimum versions from Fabric metadata are not warned in UI).
- ARCH-01, ARCH-02, ARCH-03 (lightweight style check, no Checkstyle/Spotless),
  ARCH-07, ARCH-08 (most new UI text uses keys; a few labels are still English).
- TEST-01, TEST-02, TEST-04, TEST-05, TEST-06, TEST-09 (checklist only).
- CI-01 to CI-09, CI-11 (Modrinth dry run in CI, real publish only when
  `MODRINTH_TOKEN` and `MODRINTH_PROJECT_ID` are set).

Open or infrastructure-dependent: SEC-09, SEC-10, NET-07, PRIV-02, PRIV-08, CFG-14 keybinds,
UI-07, UI-08, COMPAT-01 runtime smoke test on real clients, COMPAT-04 Mod Menu polish,
COMPAT-06 Quilt/NeoForge evaluation, ARCH-04 to ARCH-06, ARCH-09, TEST-08 automated
Xvfb harness, TEST-10 coverage report, CI-10 dependency verification metadata.

No in-game runtime test was done for 1.0.2. See `docs/TESTING.md` for the manual
checklist to run before or after release.
