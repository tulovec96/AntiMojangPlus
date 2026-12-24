<div align="center">

<img src="icon.png" alt="AntiMojangPlus icon" width="160" />

# AntiMojangPlus

**A Fabric client-side security and privacy mod for Minecraft.**

Merges ExploitPreventer, OpSec, No-Chat-Restrictions and AnarchyMod into one jar.

[![Build](https://img.shields.io/github/actions/workflow/status/tulovec96/AntiMojangPlus/release.yml?branch=main&style=for-the-badge&logo=githubactions&logoColor=white&label=build)](https://github.com/tulovec96/AntiMojangPlus/actions)
[![Release](https://img.shields.io/github/v/release/tulovec96/AntiMojangPlus?style=for-the-badge&logo=github&label=release)](https://github.com/tulovec96/AntiMojangPlus/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20%20%E2%80%93%2026.4-5cb85c?style=for-the-badge)](https://github.com/tulovec96/AntiMojangPlus/releases)
[![Loader](https://img.shields.io/badge/Loader-Fabric-dbb69f?style=for-the-badge)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-GPL--3.0--only-blue?style=for-the-badge)](LICENSE)

[Download latest release](https://github.com/tulovec96/AntiMojangPlus/releases/latest) · [Features](#-features) · [Install](#-install) · [Config](#-configuration) · [Build](#-building) · [Credits](#-credits)

</div>

---

## 📦 Download

Grab the jar that matches your Minecraft version from the
**[latest release](https://github.com/tulovec96/AntiMojangPlus/releases/latest)**.
Every release asset is named `antimojangplus-fabric-<mc-range>+v<version>.jar`.

| Minecraft | Release jar |
|---|---|
| 1.20 – 1.20.1 | `antimojangplus-fabric-1.20-1.20.1+v1.0.0.jar` |
| 1.20.2 | `antimojangplus-fabric-1.20.2+v1.0.0.jar` |
| 1.20.3 – 1.20.4 | `antimojangplus-fabric-1.20.3-1.20.4+v1.0.0.jar` |
| 1.20.5 – 1.20.6 | `antimojangplus-fabric-1.20.5-1.20.6+v1.0.0.jar` |
| 1.21 – 1.21.1 | `antimojangplus-fabric-1.21-1.21.1+v1.0.0.jar` |
| 1.21.2 – 1.21.5 | `antimojangplus-fabric-1.21.2-1.21.5+v1.0.0.jar` |
| 1.21.6 – 1.21.8 | `antimojangplus-fabric-1.21.6-1.21.8+v1.0.0.jar` |
| 1.21.9 – 1.21.10 | `antimojangplus-fabric-1.21.9-1.21.10+v1.0.0.jar` |
| 1.21.11 | `antimojangplus-fabric-1.21.11+v1.0.0.jar` |
| 26.1 – 26.1.2 | `antimojangplus-fabric-26.1-26.1.2+v1.0.0.jar` |
| 26.2 | `antimojangplus-fabric-26.2+v1.0.0.jar` |
| 26.3 | `antimojangplus-fabric-26.3+v1.0.0.jar` |
| 26.4 | `antimojangplus-fabric-26.4+v1.0.0.jar` |

> All 13 targets compile in CI. In-game behavior was not tested on every version.

---

## ✨ Features

<table>
<tr>
<td width="50%" valign="top">

### 🛡 Exploit prevention
- Sign translation and keybind probing blocks
- Local/private resource-pack URL blocking
- Per-account resource-pack cache isolation
- Shader override stripping for non-whitelisted mods
- Server pack stripping (MANUAL / ASK / ALWAYS_ON)
- Meteor Client keybind mixin fix

</td>
<td width="50%" valign="top">

### 🎭 Anti-fingerprinting
- Vanilla client brand spoofing
- Outgoing mod channel filtering
- Known-pack identifier filtering
- Whitelist: block all, auto, or custom

### 🌐 Network protection
- Channel identifier validation
- Configurable inbound packet rate limit
- Violation tracking with LOG_ONLY or BLOCK policy

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🔐 Privacy and accounts
- Chat signing: SIGN or OFF
- Mojang telemetry blocking
- Local name-ban screen bypass
- Account switcher with session tokens
- Token refresh and import/export

</td>
<td width="50%" valign="top">

### 🚫 Server access
- Offline allowlist for the blocked-server check
- Built-in anarchist server domains
- Custom domains in the config file

### 🧠 Security core
- Central `SecurityManager` and policy module
- Default-deny `PermissionService` whitelist
- Secret-redacting `SecurityLogger`
- Bounded rate limiter and abuse tracker

</td>
</tr>
</table>

---

## 📥 Install

1. Install **Fabric Loader** for your Minecraft version.
2. Put **Fabric API** in your `mods` folder.
3. Put the matching **AntiMojangPlus** jar in your `mods` folder.
4. Start the game.

⚠️ Do **not** run ExploitPreventer, OpSec, No-Chat-Restrictions or AnarchyMod at the
same time. They are listed as conflicts and use the same mixins.

---

## ⚙ Configuration

Settings are stored in `config/antimojangplus.json`.
A settings screen is available from the **AntiMojangPlus** button on the multiplayer
server list and through Mod Menu.

| Option | Default | What it does |
|---|---|---|
| `spoofAsVanilla` | `false` | Advertise a vanilla brand and block all mod content |
| `isolatePackCache` | `true` | Separate resource-pack cache per account |
| `blockLocalPackUrls` | `true` | Block pack URLs to local/private addresses |
| `translationProtection` | `true` | Block translation/keybind probing |
| `stripModShaders` | `true` | Strip server-pack shader overrides |
| `signingMode` | `SIGN` | Chat signing: `SIGN` or `OFF` |
| `disableTelemetry` | `true` | Block Mojang telemetry |
| `bypassNameBan` | `true` | Skip the local name-ban screen |
| `packetRateLimitEnabled` | `true` | Enable inbound packet rate limit |
| `maxPacketsPerSecond` | `10000` | Per-packet-type rate limit (100–1,000,000) |
| `abuseBlockingEnabled` | `true` | `true` blocks repeated violations, `false` logs only |
| `customDomains` | `[]` | Extra server domains or `*.domain` wildcards |
| `whitelistMode` | `AUTO` | `OFF` (block all), `AUTO`, or `CUSTOM` |

Default reference file: [`config/security_config/antimojangplus.default.json`](config/security_config/antimojangplus.default.json).

---

## 🛠 Building

Needs **Java 25** and Gradle wrapper (included).

```bash
# Build every Minecraft target
bash ./gradlew buildAll

# Build one target
bash ./gradlew :1.21.11:build

# Run the security-core unit tests
bash tests/run-tests.sh
```

Jars are written to `versions/<target>/build/libs/`.

### Release workflow

[`.github/workflows/release.yml`](.github/workflows/release.yml) runs on every `v*` tag
(or manually from the Actions tab). It runs the tests, builds all 13 targets, uploads the
jars as workflow artifacts and publishes a GitHub Release named
**AntiMojangPlus Fabric `<tag>`**.

```bash
git tag v1.0.1
git push origin v1.0.1
```

---

## 📊 Repository stats

<div align="center">

[![GitHub stats](https://github-readme-stats.vercel.app/api?username=tulovec96&repo=AntiMojangPlus&show_icons=true&theme=tokyonight&hide_border=true&include_all_commits=true&count_private=true)](https://github.com/tulovec96/AntiMojangPlus)

[![Top languages](https://github-readme-stats.vercel.app/api/top-langs/?username=tulovec96&repo=AntiMojangPlus&layout=compact&theme=tokyonight&hide_border=true&langs_count=6)](https://github.com/tulovec96/AntiMojangPlus)

[![GitHub streak](https://streak-stats.demolab.com?user=tulovec96&theme=tokyonight&hide_border=true)](https://github.com/tulovec96/AntiMojangPlus)

[![Activity graph](https://github-readme-activity-graph.vercel.app/graph?username=tulovec96&repo=AntiMojangPlus&theme=tokyo-night&hide_border=true)](https://github.com/tulovec96/AntiMojangPlus)

</div>

> These cards use third-party image services (github-readme-stats, streak-stats,
> github-readme-activity-graph) and load from GitHub's cache. If one is down, the text
> above still works.

---

## 📁 Project layout

```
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
├── config/security_config/    default config
├── docs/                      audit report, architecture, Modrinth text
├── tests/                     standalone security-core tests
├── versions/                  Stonecutter multi-version targets
└── .github/workflows/         build + release pipeline
```

More: [Audit report](docs/AUDIT_REPORT.md) · [Architecture](docs/ARCHITECTURE.md) · [Modrinth description](docs/MODRINTH.md)

---

## ⚠ Notes

- Client side only. It cannot change server rules or enforce server-side permissions.
- Account tokens are stored as plain text in `config/antimojangplus-accounts.json`, like
  the vanilla launcher. On Linux/macOS the mod sets owner-only permissions.
- Some behavior mirrors vanilla networking on purpose so the mod does not stand out.
- Only compilation and unit tests are verified in CI. Use at your own risk.

---

## 🧾 Credits

- **NikOverflow** — ExploitPreventer
- **tufkan1 / Aurick** — OpSec
- **Aizistral** — No-Chat-Restrictions
- **6b6t** — AnarchyMod

## 📜 License

[GPL-3.0-only](LICENSE). The project includes GPL-3.0-only code from OpSec, so the whole
combined mod is released under the same license.
