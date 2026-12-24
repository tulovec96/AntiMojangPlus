# AntiMojangPlus Mod

One cohesive client-side Minecraft (Fabric) mod that merges four separate mods into a
single Security & Exploit Prevention mod:

- **ExploitPreventer** (MIT) - translation/key resolution exploits, local HTTP via resource
  pack, device fingerprinting via the resource-pack cache.
- **OpSec Community Edition** (GPL-3.0-only) - anti-fingerprinting, channel spoofing,
  known-pack filtering, shader stripping, server pack control, chat signing, telemetry
  blocking, account manager.
- **No-Chat-Restrictions** (WTFPL) - chat/social restrictions, telemetry, name-ban gate.
- **AnarchyMod** (MIT) - local offline server allowlist.

Full audit, feature inventory, removed features and reasons are in
[docs/AUDIT_REPORT.md](docs/AUDIT_REPORT.md). Architecture is in
[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

> **License:** The combined work is GPL-3.0-only because it incorporates OpSec
> (GPL-3.0-only). MIT and WTFPL sources are compatible with GPL-3.0. Originals are kept
> unchanged in the parent directory.

## Features

### Exploit prevention
- Translation-key and keybind resolution protection for server packets (sign/anvil
  translation exploit, keybind probing, fallback values preserved).
- Block local/private resource-pack URLs and redirects (DNS resolution checks all addresses).
- Per-account resource-pack cache isolation to stop cross-account fingerprinting.
- Strip server-pack shader overrides for non-whitelisted mods (GPU-DoS / GUI crash defense).
- Optional server-pack stripping (MANUAL / ASK / ALWAYS_ON) with language data preserved.
- Meteor Client broken key-resolution mixin cancellation (Meteor Fix).

### Network security
- Validate channel/packet identifiers before use (fails closed on malformed IDs).
- Configurable inbound packet rate limit (token bucket, bounded key map) to reduce resource
  exhaustion. Applied per packet type at the inbound handle path.
- Outgoing channel spoofing and known-pack filtering with mod whitelist.

### Authorization
- Centralized permission logic (`PermissionService`) with default-deny whitelist modes:
  BLOCK_ALL, AUTO (mods with channels), CUSTOM (explicit local list), plus dependency closure.
- Authorization never accepts permission data from server packets.
- Debug/admin command is off by default. Account import/export require local user action.

### Runtime and privacy
- Chat signing control (SIGN / OFF), telemetry blocking, local name-ban UI bypass.
- Account manager with bounded import/load, URL-encoded token refresh, atomic save and
  best-effort owner-only POSIX permissions on the token file.
- Central security logging with severity and secret redaction (tokens/passwords masked).
- Repeated-violation tracking with configurable LOG_ONLY vs BLOCK response. No automatic
  destructive punishment (no kicks/bans/account actions).

### Server access
- Offline local allowlist for the client blocked-server check. Built-in anarchist server
  domains plus user custom domains in the same unified config file.

## Requirements
- Minecraft 1.20 - 26.4 (Stonecutter multi-version), Fabric Loader, Fabric API.
- Build all versions with `./gradlew buildAll`. The release workflow builds every target on
  a `v*` tag and publishes a GitHub Release named `AntiMojangPlus Fabric <tag>` with
  `antimojangplus-fabric-<mcrange>+v<version>.jar` assets.
- Only compilation is verified for all targets; in-game behavior was not tested.

## Install
1. Build: `./gradlew buildAll` (Windows: `gradlew.bat buildAll`).
2. Put the matching `versions/<mc>/build/libs/antimojangplus-fabric-<mc>+v1.0.0.jar` and
   Fabric API in `.minecraft/mods/`.
3. Do **not** install ExploitPreventer, OpSec, No-Chat-Restrictions or AnarchyMod at the
   same time. The manifest declares them as breaks to prevent mixin conflicts.

## Configuration
The mod reads and writes `config/antimojangplus.json` in the game directory. A documented
default is in [config/security_config/antimojangplus.default.json](config/security_config/antimojangplus.default.json).
A settings screen is available from the "AntiMojangPlus" button on the multiplayer server
list and through Mod Menu.

Notable settings not shown in the screen yet (edit the JSON file, then restart):
- `customDomains`: array of hostnames or `*.domain` wildcards for the local server allowlist.
- `bypassNameBan`: boolean (default true) for the NCR-derived name-ban gate.
- `packetRateLimitEnabled` / `maxPacketsPerSecond`: inbound packet rate limit (100 to
  1,000,000; default 10,000).
- `abuseBlockingEnabled`: `true` blocks repeated violations, `false` only logs them.

## Tests
Pure security-core unit tests (no Minecraft needed):
```
bash tests/run-tests.sh
```
The script compiles the pure classes with `javac` and runs 77 assertions.

## Known limitations
- This is a client-side mod. It cannot enforce server-side authorization or server rules.
- Only the Minecraft 1.21.11 target was compiled and packaged. In-game behavior was not
  verified in a running client in this environment.
- The account token file is still stored in plaintext (like the vanilla launcher). POSIX
  permission hardening is a no-op on Windows; protect the file with OS permissions.
- No-Chat-Restrictions' profanity-filter toggle was not ported (no stable portable API in
  the verified target); telemetry, chat signing and name-ban features were.
- Resource-pack URL blocking mirrors vanilla redirect behavior for anti-fingerprinting and
  may deliberately touch a blocked host (documented in the audit report).
