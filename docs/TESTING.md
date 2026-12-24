# Testing

## Automated checks

| Check | Command | Covers |
|---|---|---|
| Policy and config tests | `bash tests/run-tests.sh` | config defaults, bad JSON, clamping, migrations, save/load, IPv4/IPv6 ranges, URL policy, DNS cache, component limits, redaction, audit log, rate limiter, abuse tracker, profiles, presets, risk warnings, local rules, rule tester, diagnostics, startup guard, rotating log, backups, diff, fuzzing |
| Style check | `python tests/style_check.py` | LF line endings, no tabs or trailing whitespace in Java, lang JSON key parity |
| Version table | `python scripts/generate_version_table.py --check README.md` | README table matches per-version `gradle.properties` |
| All targets | `bash ./gradlew buildAll --no-daemon` | 13 Fabric targets compile and package |
| Jar validation | `python tests/validate_jars.py --dir dist` | 13 jars, metadata, version, license, icon, mixin classes, no dev files |

## Manual runtime checklist (not automated in CI)

Run this for a release on at least one target per major line (1.20.1, 1.21.1,
1.21.11, 26.1, 26.4). Xvfb automation is documented as future work (TEST-08);
it needs a local test server, software OpenGL and an offline account setup.

1. Launch the client with Fabric API and the jar.
   - Log contains `[AntiMojangPlus] Self-test: passed=... failed=0`.
   - No mixin errors in `logs/latest.log`.
2. Open Multiplayer. On first launch the setup wizard appears; Finish saves
   `onboardingDone=true` in `config/antimojangplus.json`.
3. Open the settings button. Every tab opens and the version label shows `v<version>`.
4. Join a local test server.
   - `config/antimojangplus.json` is created with `schemaVersion: 2` and backups appear
     as `.bak.1` after later saves.
5. Translation probe: put a sign containing a translation key of an installed mod.
   - The key is not resolved; log shows `TRANSLATION_KEY_PROTECTION` when logging is on.
6. Resource pack probe: start a pack with a `http://127.0.0.1/` URL or a redirect to a
   private address.
   - Request is blocked; `LOCAL_HTTP_REQUEST_BLOCK` appears in logs and the log viewer.
7. Channel flood: send many custom payloads on one channel.
   - Per-channel limiter logs `CHANNEL_RATE_LIMIT`; adaptive log level rises and resets
     after 60 seconds of quiet.
8. Accounts tab: the token warning screen appears once; Open Config Folder opens the
   folder; Copy Accounts JSON clears the clipboard after 30 seconds if unchanged.
9. Tools tab: host tester shows `serverAccess`, `allowlist`, `profile` and `rules`
   lines; Copy Diagnostics Report contains no hostnames, IPs, URLs or tokens.
10. Dashboard tab: counters increase after blocks; Clear Metrics resets them; Panic
    Pause stops blocking until toggled again or `/amp panic` is run.
11. Kill the process and start again: safe mode is active, Dashboard shows the banner,
    Exit Safe Mode resumes protections.
12. Unclean config: write invalid JSON to `config/antimojangplus.json`, start the game.
    - A `.invalid-<time>` copy is created, defaults load, log states the reason.
