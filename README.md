<a href="https://github.com/tulovec96/AntiMojangPlus">
  <img src="banner.svg" alt="AntiMojangPlus — Fabric security and privacy mod for Minecraft" width="100%" />
</a>

<div align="center">

**One Fabric client mod for exploit prevention, anti-fingerprinting and privacy.**  
Merges ExploitPreventer, OpSec, No-Chat-Restrictions and AnarchyMod into one jar.

[![Latest release](https://img.shields.io/github/v/release/tulovec96/AntiMojangPlus?style=for-the-badge&logo=github&label=release&color=7c3aed)](https://github.com/tulovec96/AntiMojangPlus/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/tulovec96/AntiMojangPlus/total?style=for-the-badge&logo=github&label=downloads&color=0e7490)](https://github.com/tulovec96/AntiMojangPlus/releases)
[![Build status](https://img.shields.io/github/actions/workflow/status/tulovec96/AntiMojangPlus/release.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=build%20all)](https://github.com/tulovec96/AntiMojangPlus/actions)
[![Last commit](https://img.shields.io/github/last-commit/tulovec96/AntiMojangPlus?style=for-the-badge&logo=git&color=16a34a)](https://github.com/tulovec96/AntiMojangPlus/commits/main)
[![License](https://img.shields.io/badge/license-GPL--3.0--only-3b82f6?style=for-the-badge)](LICENSE)
[![Stars](https://img.shields.io/github/stars/tulovec96/AntiMojangPlus?style=for-the-badge&logo=github&color=f59e0b)](https://github.com/tulovec96/AntiMojangPlus/stargazers)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20%20%E2%80%93%2026.4-5cb85c?style=for-the-badge)](https://github.com/tulovec96/AntiMojangPlus/releases)
[![Loader](https://img.shields.io/badge/loader-Fabric-dbb69f?style=for-the-badge)](https://fabricmc.net/)

<a href="https://github.com/tulovec96/AntiMojangPlus/releases/latest"><b>⬇ Download latest release</b></a>

</div>

---

## 📑 Contents

| | | |
|---|---|---|
| [🎯 What it blocks](#-what-it-blocks) | [✨ Features](#-features) | [🧩 Merged from](#-merged-from) |
| [📥 Install](#-install) | [🗂 Version map](#-supported-versions) | [⚙️ Configuration](#-configuration) |
| [🧭 How it works](#-how-it-works) | [🛠 Building & releasing](#-building--releasing) | [📊 Repo stats](#-repository-stats) |
| [📁 Layout](#-project-layout) | [❓ FAQ](#-faq) | [🧾 Credits](#-credits) |

---

## 🎯 What it blocks

| Attack | What a malicious server tries to do | AntiMojangPlus defense | Default |
|---|---|:---:|:---:|
| Sign translation exploit | Put translation keys in a sign to learn your installed mods and keybinds | Blocks non-vanilla translation and keybind resolution in server packets | ✅ |
| Keybind probing | Probe custom keybind names for mod detection | Returns vanilla defaults or blocks mod keys | ✅ |
| Local HTTP via resource pack | Send pack URLs to `localhost` / LAN to scan your network | Blocks local/private URLs, including redirect hops, with full DNS checks | ✅ |
| Pack-cache fingerprinting | Match accounts via cached server resource packs | Separate pack cache per account UUID | ✅ |
| Shader override attack | Ship shaders under a mod's namespace to crash or blank it | Strips server-pack shaders for non-whitelisted mods | ✅ |
| Mod channel probing | Read registered plugin channels to find mods | Filters outgoing mod channels and validates inbound IDs | ✅ |
| Known-pack fingerprint | Read mod pack identifiers from the config handshake | Strips non-whitelisted mod packs | ✅ |
| Client brand detection | Read your client brand to see if you are modded | Optional `vanilla` brand spoof | ⚙️ |
| Forced server resource packs | Force packs you cannot turn off | Optional pack stripping with language data kept | ⚙️ |
| Chat tracking | Link signed chat messages to your account | Optional no-signing mode | ⚙️ |
| Mojang telemetry | Collect usage and performance data | Disables telemetry sessions | ✅ |
| Packet floods | Exhaust client resources with packet spam | Configurable token-bucket packet rate limit | ✅ |
| Repeated probes | Keep trying after a block | Violation counter with configurable BLOCK / LOG_ONLY | ✅ |

---

## ✨ Features

| | |
|---|---|
| 🛡 **Exploit prevention**<br/>Translation & keybind protection · local URL blocking · pack cache isolation · shader strip · server-pack strip (MANUAL / ASK / ALWAYS_ON) · Meteor Client fix | 🎭 **Anti-fingerprinting**<br/>Vanilla brand spoof · channel filtering · known-pack filtering · whitelist (`OFF` / `AUTO` / `CUSTOM`) with dependency closure |
| 🌐 **Network protection**<br/>Identifier validation · per-type and per-channel rate limits with burst size · adaptive logging · packet size cap · local rules file · host/channel rule tester | 🔐 **Privacy & accounts**<br/>Chat signing (`SIGN` / `OFF`) · telemetry blocking · local name-ban bypass · account manager with tokens, refresh, import/export · session health · copy JSON clears clipboard after 30 s |
| 🚫 **Server access**<br/>Offline allowlist for the blocked-server check · built-in anarchist domains · custom domain editor · per-server profiles with host matching and channel lists | 🧠 **Security core**<br/>Central `SecurityManager` · default-deny `PermissionService` · redacting `SecurityLogger` · startup self-test · safe mode · panic pause (`/amp panic`) · dashboard, log viewer and redacted diagnostics |
| 🛠 **Settings and config**<br/>Tabs: Protection, Whitelist, Misc, Accounts, Network, Servers, Dashboard, Tools · presets with diff preview · risk warnings with one-click fixes · backups and restore · export/import/reload · setup wizard | 🧪 **Quality**<br/>Pure policy core with 484 standalone checks · config schema v2 with migrations · jar validation · 13-target CI matrix · `SHA256SUMS.txt` on every release |

---

## 🧩 Merged from

| Original mod | Author | What it adds here |
|---|---|---|
| **ExploitPreventer** | NikOverflow | Translation/keybind probing blocks, local pack URL block, pack-cache isolation, shader and pack stripping, channel validation, rate limiting |
| **OpSec** | tufkan1 / Aurick | Brand/channel/known-pack spoofing, shader/pack stripping, key resolution protection, chat signing, telemetry block, account manager |
| **No-Chat-Restrictions** | Aizistral | Chat and social restriction removal, telemetry off by default, name-ban screen bypass |
| **AnarchyMod** | 6b6t | Local offline allowlist for the blocked-server check, built-in anarchist server domains, custom domains |

---

## 📥 Install

1. Install **Fabric Loader** for your Minecraft version.
2. Put **Fabric API** in your `mods` folder.
3. Put the matching **AntiMojangPlus Fabric** jar in your `mods` folder.
4. Launch Minecraft.

```text
.minecraft/
└── mods/
    ├── fabric-api-<version>.jar
    └── antimojangplus-fabric-<mc-range>+v1.0.2.jar
```

> [!WARNING]
> Do **not** install ExploitPreventer, OpSec, No-Chat-Restrictions or AnarchyMod at the
> same time. They are listed as conflicts and use the same mixins.

### Supported versions

| Minecraft | Java | Version range | Jar name |
|---|---|---|---|
| 1.20.1 | 21 | `>=1.20 <=1.20.1` | `antimojangplus-fabric-1.20-1.20.1+v1.0.2.jar` |
| 1.20.2 | 21 | `>=1.20.2 <=1.20.2` | `antimojangplus-fabric-1.20.2+v1.0.2.jar` |
| 1.20.4 | 21 | `>=1.20.3 <=1.20.4` | `antimojangplus-fabric-1.20.3-1.20.4+v1.0.2.jar` |
| 1.20.6 | 21 | `>=1.20.5 <=1.20.6` | `antimojangplus-fabric-1.20.5-1.20.6+v1.0.2.jar` |
| 1.21.1 | 21 | `>=1.21 <=1.21.1` | `antimojangplus-fabric-1.21-1.21.1+v1.0.2.jar` |
| 1.21.4 | 21 | `>=1.21.2 <=1.21.5` | `antimojangplus-fabric-1.21.2-1.21.5+v1.0.2.jar` |
| 1.21.6 | 21 | `>=1.21.6 <=1.21.8` | `antimojangplus-fabric-1.21.6-1.21.8+v1.0.2.jar` |
| 1.21.9 | 21 | `>=1.21.9 <=1.21.10` | `antimojangplus-fabric-1.21.9-1.21.10+v1.0.2.jar` |
| 1.21.11 | 21 | `>=1.21.11 <26.1` | `antimojangplus-fabric-1.21.11+v1.0.2.jar` |
| 26.1.2 | 25 | `>=26.1 <26.2` | `antimojangplus-fabric-26.1-26.1.2+v1.0.2.jar` |
| 26.2 | 25 | `>=26.2 <26.3` | `antimojangplus-fabric-26.2+v1.0.2.jar` |
| 26.3 | 25 | `>=26.3 <26.4` | `antimojangplus-fabric-26.3+v1.0.2.jar` |
| 26.4 | 25 | `>=26.4 <26.5` | `antimojangplus-fabric-26.4+v1.0.2.jar` |

All targets compile in CI. In-game testing was not done on every version.

---

## ⚙ Configuration

Settings live in `config/antimojangplus.json`. Open the **AntiMojangPlus** button on the
multiplayer server list, or use Mod Menu.

| Option | Default | Description |
|---|---|---|
| `spoofAsVanilla` | `false` | Advertise a vanilla brand and block all mod content |
| `isolatePackCache` | `true` | Separate resource-pack cache per account |
| `blockLocalPackUrls` | `true` | Block pack URLs to local/private addresses |
| `stripModShaders` | `true` | Strip server-pack shader overrides |
| `translationProtection` | `true` | Block translation/keybind probing |
| `signingMode` | `SIGN` | Chat signing: `SIGN` or `OFF` |
| `disableTelemetry` | `true` | Block Mojang telemetry |
| `bypassNameBan` | `true` | Skip the local name-ban screen |
| `allowAllBlockedServers` | `true` | Allow any server on Mojang's blocked list (`false` = only the allowlist) |
| `packetRateLimitEnabled` | `true` | Enable the inbound packet rate limit |
| `maxPacketsPerSecond` | `10000` | Per-packet-type limit (100 – 1,000,000) |
| `packetBurstSize` | `10000` | Short burst allowed before the limit applies |
| `channelRateLimitEnabled` | `true` | Separate limit for each custom channel |
| `maxPacketsPerChannel` | `2000` | Per-channel packets per second |
| `adaptiveRateLimitEnabled` | `true` | Raise logging for one flooding type; resets after 60 s quiet |
| `maxPacketBytes` | `2097152` | Drop inbound packets larger than this |
| `abuseBlockingEnabled` | `true` | `true` blocks repeats, `false` only logs |
| `stripServerPackFonts` | `false` | Strip server pack fonts for non-whitelisted mods (may break visuals) |
| `profilesEnabled` | `true` | Apply per-server profiles while connected |
| `rulesEnabled` | `false` | Load `config/antimojangplus-rules.json` (local data only) |
| `reduceMotion` | `false` | Reduce UI animations |
| `configBackupsEnabled` | `true` | Keep the last 3 config backups (`.bak.1`–`.bak.3`) |
| `customDomains` | `[]` | Extra domains or `*.domain` wildcards |
| `whitelistMode` | `AUTO` | `OFF` (block all), `AUTO`, or `CUSTOM` |

New in 1.0.2: `schemaVersion` is `2`. Old v1 files migrate automatically and are
saved in the new format. Every option above is editable in the settings screen.
Per-server profiles live in the same file under `profiles`. A sample local rules file
is at [`config/security_config/antimojangplus-rules.example.json`](config/security_config/antimojangplus-rules.example.json).

<details>
<summary><b>Default config file</b></summary>

```json
{
  "schemaVersion": 2,
  "settings": {
    "spoofAsVanilla": false,
    "isolatePackCache": true,
    "blockLocalPackUrls": true,
    "stripModShaders": true,
    "translationProtection": true,
    "fakeDefaultKeybinds": true,
    "meteorFix": true,
    "packStripMode": "MANUAL",
    "showAlerts": true,
    "showToasts": true,
    "logDetections": true,
    "debugAlerts": false,
    "debugCommand": false,
    "signingMode": "SIGN",
    "disableTelemetry": true,
    "bypassNameBan": true,
    "allowAllBlockedServers": true,
    "packetRateLimitEnabled": true,
    "maxPacketsPerSecond": 10000,
    "packetBurstSize": 10000,
    "channelRateLimitEnabled": true,
    "maxPacketsPerChannel": 2000,
    "adaptiveRateLimitEnabled": true,
    "maxPacketBytes": 2097152,
    "abuseBlockingEnabled": true,
    "stripServerPackFonts": false,
    "profilesEnabled": true,
    "rulesEnabled": false,
    "onboardingDone": false,
    "tokenWarningShown": false,
    "reduceMotion": false,
    "configBackupsEnabled": true,
    "customDomains": [],
    "buttonX": -1,
    "buttonY": -1,
    "alertHintShown": false,
    "whitelistMode": "AUTO",
    "whitelistedMods": []
  },
  "profiles": {}
}
```

Full file: [`config/security_config/antimojangplus.default.json`](config/security_config/antimojangplus.default.json).

</details>

---

## 🧭 How it works

```mermaid
flowchart LR
    S[Untrusted server packet] --> D[Packet egress / ingress hooks]
    D --> V{NetworkGuard}
    V -- malformed ID --> L[SecurityManager.reportViolation]
    V -- rate limit hit --> L
    V -- valid --> T[Translation / keybind protection]
    V -- valid --> C[Channel and known-pack filter]
    V -- valid --> P[Resource-pack guard]
    T --> R{Mod whitelisted?}
    C --> R
    P --> R
    R -- PermissionService --> O[Allow]
    R -- default deny --> B[Block / log]
    L --> A[AbuseTracker + SecurityLogger]
    O --> G[Client continues]
```

| Layer | Responsibility |
|---|---|
| **Config** | Validates types, clamps numbers, canonicalizes domains, applies module state |
| **SecurityManager** | Module on/off state, centralized violation reporting, policy |
| **PermissionService** | Default-deny whitelist logic; never trusts server input |
| **NetworkGuard** | Channel ID validation and bounded packet rate limit |
| **SecurityLogger** | `[time] [LEVEL] [category]` lines with token/password redaction |
| **Account manager** | Bounded load/import, URL-encoded refresh, owner-only file permissions where supported |

### Security limits

- Packet limiter keys: 256 · violation subjects: 512 · custom domains: 256
- Account load: 1 MiB max · import: 64 KiB / 100 accounts
- Log line: 1024 chars after redaction · async log queue: 1024 entries
- No automatic destructive punishments. Blocking only drops the single offending request.

Read more: [Audit report](docs/AUDIT_REPORT.md) · [Architecture](docs/ARCHITECTURE.md) · [Improvement plan](docs/IMPROVEMENT_PLAN.md)

---

## 🛠 Building & releasing

Requires **Java 25**.

```bash
# Every Minecraft target
bash ./gradlew buildAll

# One target
bash ./gradlew :1.21.11:build

# Security-core tests (no Minecraft needed)
bash tests/run-tests.sh
```

Jars are written to `versions/<target>/build/libs/`.

<details>
<summary><b>Release workflow</b></summary>

[`.github/workflows/release.yml`](.github/workflows/release.yml) runs on a `v*` tag or
from **Actions → Run workflow**. It:

1. Runs the security tests
2. Builds all 13 Minecraft targets with `./gradlew buildAll`
3. Uploads the jars as workflow artifacts
4. Publishes a GitHub Release named **AntiMojangPlus Fabric `<tag>`**

```bash
git tag v1.0.1
git push origin v1.0.1
```

</details>

---

## 📊 Repository stats

<div align="center">

<a href="https://github.com/tulovec96/AntiMojangPlus">
  <img src="https://github-readme-stats.vercel.app/api?username=tulovec96&repo=AntiMojangPlus&show_icons=true&theme=tokyonight&hide_border=true&include_all_commits=true&count_private=true" alt="GitHub stats" height="180" />
</a>
<a href="https://github.com/tulovec96/AntiMojangPlus">
  <img src="https://streak-stats.demolab.com?user=tulovec96&theme=tokyonight&hide_border=true" alt="GitHub streak" height="180" />
</a>

<a href="https://github.com/tulovec96/AntiMojangPlus">
  <img src="https://github-readme-stats.vercel.app/api/top-langs/?username=tulovec96&repo=AntiMojangPlus&layout=compact&theme=tokyonight&hide_border=true&langs_count=6" alt="Top languages" height="160" />
</a>
<a href="https://github.com/tulovec96/AntiMojangPlus">
  <img src="https://github-readme-stats.vercel.app/api/pin/?username=tulovec96&repo=AntiMojangPlus&theme=tokyonight&hide_border=true" alt="Pinned repo" height="160" />
</a>

<br/>

<img src="https://github-readme-activity-graph.vercel.app/graph?username=tulovec96&repo=AntiMojangPlus&theme=tokyo-night&hide_border=true&area=true" alt="Activity graph" width="95%" />

</div>

> [!NOTE]
> Stats cards load from third-party image services (github-readme-stats,
> streak-stats, github-readme-activity-graph). They may show cached data or fail if a
> service is down; the rest of the README still works.

---

## 📁 Project layout

```text
AntiMojangPlus/
├── src/
│   ├── main/java/com/antimojangplus/        mod entry point
│   ├── client/java/com/antimojangplus/
│   │   ├── core/              config, command, SecurityManager
│   │   ├── exploit_prevention/
│   │   ├── network/           RateLimiter, NetworkGuard
│   │   ├── authentication/    account manager
│   │   ├── permissions/       ModRegistry, PermissionService
│   │   ├── monitoring/        SecurityLogger, AbuseTracker
│   │   ├── server_access/     DomainAllowlist
│   │   ├── utilities/         InputValidator, lang
│   │   └── mixin/             vanilla/Fabric hooks
│   ├── main/resources/        fabric.mod.json, icon, lang
│   └── client/resources/      mixin config, Meteor fix service
├── config/security_config/    default config, local rules example
├── docs/                      architecture, testing, translations, keychain decision
├── scripts/                   version table generator
├── tests/                     standalone tests, style check, jar validator
├── versions/                  Stonecutter multi-version targets
└── .github/workflows/         CI + 13-target release pipeline
```

Also see [docs/MODRINTH.md](docs/MODRINTH.md) for the Modrinth page text.

---

## ❓ FAQ

<details>
<summary><b>Does this work on singleplayer or LAN?</b></summary>
<br/>
Yes. The protections mainly target server packets, so singleplayer is mostly unaffected.
Local URL blocking skips the check when you are already connected to a local address.
</details>

<details>
<summary><b>Why is my chat not sending on some servers?</b></summary>
<br/>
If <code>signingMode</code> is <code>OFF</code>, servers that enforce secure chat will
reject your messages. Set it back to <code>SIGN</code> if you need chat on those servers.
</details>

<details>
<summary><b>Will this get me banned?</b></summary>
<br/>
AntiMojangPlus is a privacy and security mod. It is not meant to bypass server rules or
give you an unfair advantage. Use it at your own risk and follow the rules of the server
you join.
</details>

<details>
<summary><b>Where are my accounts stored?</b></summary>
<br/>
In <code>config/antimojangplus-accounts.json</code> as plain text, like the vanilla
launcher. On Linux/macOS the mod sets owner-only file permissions. On Windows, protect
the file with your user folder permissions.
</details>

<details>
<summary><b>How do I pause all protections in an emergency?</b></summary>
<br/>
Open Settings → Dashboard and press <code>Panic Pause</code>, or run <code>/amp panic</code>
in chat. Protections pause for this session only and the config file is not changed.
Run the command again or toggle the button to resume. <code>/amp status</code> shows
active modules and counters.
</details>

<details>
<summary><b>Where do I report a bug or see test steps?</b></summary>
<br/>
Use Tools → <code>Copy Diagnostics Report</code> (redacted: no tokens, hosts, IPs or
URLs) and attach it to an issue. Manual runtime checks are listed in
<a href="docs/TESTING.md">docs/TESTING.md</a>; security reports go through
<a href="SECURITY.md">SECURITY.md</a>.
</details>

<details>
<summary><b>Why does the new UI text show in English in my language?</b></summary>
<br/>
Version 1.0.2 adds about 140 new text keys. All language files have the full key set,
but new keys use the English text until reviewed. See
<a href="docs/TRANSLATIONS.md">docs/TRANSLATIONS.md</a>.
</details>

<details>
<summary><b>Why does the mod have GPL-3.0-only and not All Rights Reserved?</b></summary>
<br/>
It includes code from OpSec, which is licensed under GPL-3.0-only. That license requires
the combined release to stay GPL-3.0-only.
</details>

---

<div align="center">

### 🧾 Credits

**NikOverflow** — ExploitPreventer · **tufkan1 / Aurick** — OpSec  
**Aizistral** — No-Chat-Restrictions · **6b6t** — AnarchyMod

[![License](https://img.shields.io/badge/License-GPL--3.0--only-blue?style=flat-square)](LICENSE)

Made with ❤️ for Fabric

</div>
