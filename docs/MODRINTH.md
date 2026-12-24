# AntiMojangPlus

## 1.0.2 highlights

- New settings tabs: Network, Servers, Dashboard, Tools. Dashboard, log viewer, rule tester, profiles, presets, backups and setup wizard.
- Per-packet-type and per-channel rate limits, packet size cap, local rules file, startup self-test and safe mode.
- Config schema v2 with migrations and backups. Redacted diagnostics copy.


A Fabric client mod that puts four privacy mods into one jar. It stops a bunch of server-side tricks used to detect your mods, track your accounts, or probe your local network.

It is the merge of ExploitPreventer, OpSec, No-Chat-Restrictions and AnarchyMod (the offline 9b9t fork).

## What it does

**Blocks known client exploits**
- Sign translation and keybind probing (the "wurst sign exploit")
- Resource pack URLs that point at localhost or your LAN
- Per-account resource pack cache, so servers can't match accounts by cached packs
- Server pack shaders that target a mod you installed (can crash the game or blank a mod's GUI)
- Optional server pack stripping, with language files kept so probes still get a vanilla answer
- Cancels Meteor Client's old keybind mixin if you have Meteor installed

**Stops mod detection**
- Spoofs your client brand to `vanilla`
- Filters the mod channels you send to the server
- Filters known pack IDs
- Whitelist with three modes: block everything, auto (mods with channels), or a custom list

**Network protection**
- Checks channel IDs before use
- Packet rate limit you can tune in the config (10k packets/sec by default)
- Counts repeated violations. Blocking can be switched to log-only in the config

**Privacy and accounts**
- Chat signing: always sign, or never sign
- Blocks Mojang telemetry
- Skips the local name-ban screen
- Account switcher with session tokens, token refresh, import/export

**Server allowlist**
- Lets you bypass the client-side blocked-server check for built-in anarchist servers and any domains you add

## Requirements

- Minecraft 1.21.11
- Fabric Loader
- Fabric API
- Java 21

Only the 1.21.11 build has been compiled and tested. Other versions might work after some changes, but I haven't tested them.

## Install

Drop the jar and Fabric API into `.minecraft/mods`.

Don't run it with ExploitPreventer, OpSec, No-Chat-Restrictions or AnarchyMod. They are listed as conflicts and will fight over the same mixins.

## Config

Settings live in `config/antimojangplus.json`. There's a settings screen behind the **AntiMojangPlus** button on the multiplayer server list (and in Mod Menu if you have it).

A few things are file-only for now:
- `customDomains` — server hostnames or `*.domain` wildcards
- `bypassNameBan` — true by default
- `packetRateLimitEnabled` / `maxPacketsPerSecond`
- `abuseBlockingEnabled` — true blocks repeated violations, false only logs them

## Notes

- Client side only. It can't change server rules.
- Account tokens are stored as plain text in `config/antimojangplus-accounts.json`, same as the vanilla launcher does. On Linux/macOS the mod sets owner-only permissions; on Windows the file relies on your user folder permissions.
- Some features mirror vanilla network behavior on purpose (for example redirect handling) so the mod doesn't stand out.

## Credits

- NikOverflow — ExploitPreventer
- tufkan1 / Aurick — OpSec
- Aizistral — No-Chat-Restrictions
- 6b6t — AnarchyMod

License: GPL-3.0-only.
