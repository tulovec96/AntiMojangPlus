<div align="center">

<img src="icon.png" alt="AntiMojangPlus" width="150" />

<h1>AntiMojangPlus</h1>

<p><b>One Fabric client mod for exploit prevention, anti-fingerprinting and privacy.</b><br/>
Merges ExploitPreventer, OpSec, No-Chat-Restrictions and AnarchyMod into a single jar.</p>

<a href="https://github.com/tulovec96/AntiMojangPlus/releases/latest">
  <img src="https://img.shields.io/github/v/release/tulovec96/AntiMojangPlus?style=for-the-badge&logo=github&label=latest%20release&color=6e40c9" alt="Latest release" />
</a>
<a href="https://github.com/tulovec96/AntiMojangPlus/actions/workflows/release.yml">
  <img src="https://img.shields.io/github/actions/workflow/status/tulovec96/AntiMojangPlus/release.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=build%20all" alt="Build status" />
</a>
<img src="https://img.shields.io/badge/Minecraft-1.20%20%E2%80%93%2026.4-5cb85c?style=for-the-badge" alt="Minecraft versions" />
<img src="https://img.shields.io/badge/Loader-Fabric-dbb69f?style=for-the-badge" alt="Fabric" />
<a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0--only-3b82f6?style=for-the-badge" alt="License" /></a>

<br/><br/>

<a href="https://github.com/tulovec96/AntiMojangPlus/releases/latest"><b>⬇ Download</b></a>
&nbsp;·&nbsp;
<a href="#-what-it-blocks"><b>Protections</b></a>
&nbsp;·&nbsp;
<a href="#-install"><b>Install</b></a>
&nbsp;·&nbsp;
<a href="#-configuration"><b>Config</b></a>
&nbsp;·&nbsp;
<a href="#-how-it-works"><b>How it works</b></a>
&nbsp;·&nbsp;
<a href="#-building--releasing"><b>Build</b></a>
&nbsp;·&nbsp;
<a href="#-faq"><b>FAQ</b></a>

</div>

---

## 🎯 What it blocks

| Attack | What a malicious server tries to do | AntiMojangPlus defense | Default |
|---|---|---|---|
| Sign translation exploit | Put translation keys in a sign to learn your installed mods and keybinds | Blocks non-vanilla translation and keybind resolution in server packets | ✅ On |
| Keybind probing | Probe custom keybind names for mod detection | Returns vanilla defaults or blocks mod keys | ✅ On |
| Local HTTP via resource pack | Send pack URLs to `localhost` / LAN to scan your network | Blocks local/private URLs, including redirect hops, with full DNS checks | ✅ On |
| Pack-cache fingerprinting | Match accounts via cached server resource packs | Separate pack cache per account UUID | ✅ On |
| Shader override attack | Ship shaders under a mod's namespace to crash or blank it | Strips server-pack shaders for non-whitelisted mods | ✅ On |
| Mod channel probing | Read registered plugin channels to find mods | Filters outgoing mod channels and validates inbound IDs | ✅ On |
| Known-pack fingerprint | Read mod pack identifiers from the config handshake | Strips non-whitelisted mod packs | ✅ On |
| Client brand detection | Read your client brand to see if you are modded | Optional `vanilla` brand spoof | ⚙️ Optional |
| Forced server resource packs | Force packs you cannot turn off | Optional pack stripping with language data kept | ⚙️ Optional |
| Chat tracking | Link signed chat messages to your account | Optional no-signing mode | ⚙️ Configurable |
| Mojang telemetry | Collect usage and performance data | Disables telemetry sessions | ✅ On |
| Packet floods | Exhaust client resources with packet spam | Configurable token-bucket packet rate limit | ✅ On |
| Repeated probes | Keep trying after a block | Violation counter with configurable BLOCK / LOG_ONLY | ✅ On |

---

## ✨ Features

| Category | Highlights |
|---|---|
| 🛡 **Exploit prevention** | Translation & keybind protection, local URL blocking, pack cache isolation, shader strip, server-pack strip (MANUAL / ASK / ALWAYS_ON), Meteor Client fix |
| 🎭 **Anti-fingerprinting** | Vanilla brand spoof, channel filtering, known-pack filtering, whitelist (`OFF` / `AUTO` / `CUSTOM`) with dependency closure |
| 🌐 **Network protection** | Identifier validation, configurable inbound packet rate limit, repeated-violation tracking |
| 🔐 **Privacy & accounts** | Chat signing (`SIGN` / `OFF`), telemetry blocking, local name-ban bypass, account manager with tokens, refresh, import/export |
| 🚫 **Server access** | Offline allowlist for the blocked-server check, built-in anarchist domains, custom domains |
| 🧠 **Security core** | Central `SecurityManager`, default-deny `PermissionService`, redacting `SecurityLogger`, bounded rate limiter and abuse tracker |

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
    └── antimojangplus-fabric-<mc-range>+v1.0.0.jar
```

> [!WARNING]
> Do **not** install ExploitPreventer, OpSec, No-Chat-Restrictions or AnarchyMod at the
> same time. They are listed as conflicts and use the same mixins.

### Supported versions

| Minecraft | Jar |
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
| `packetRateLimitEnabled` | `true` | Enable the inbound packet rate limit |
| `maxPacketsPerSecond` | `10000` | Per-packet-type limit (100 – 1,000,000) |
| `abuseBlockingEnabled` | `true` | `true` blocks repeats, `false` only logs |
| `customDomains` | `[]` | Extra domains or `*.domain` wildcards |
| `whitelistMode` | `AUTO` | `OFF` (block all), `AUTO`, or `CUSTOM` |

<details>
<summary><b>Default config file</b></summary>

```json
{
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
    "packetRateLimitEnabled": true,
    "maxPacketsPerSecond": 10000,
    "abuseBlockingEnabled": true,
    "customDomains": [],
    "whitelistMode": "AUTO",
    "whitelistedMods": []
  }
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

Read more: [Audit report](docs/AUDIT_REPORT.md) · [Architecture](docs/ARCHITECTURE.md)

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
├── config/security_config/    default config
├── docs/                      audit report, architecture, Modrinth text
├── tests/                     standalone security-core tests
├── versions/                  Stonecutter multi-version targets
└── .github/workflows/         build + release pipeline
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
If `signingMode` is <code>OFF</code>, servers that enforce secure chat will reject your
messages. Set it back to <code>SIGN</code> if you need chat on those servers.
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
<summary><b>Why does the mod have GPL-3.0-only and not All Rights Reserved?</b></summary>
<br/>
It includes code from OpSec, which is licensed under GPL-3.0-only. That license requires
the combined release to stay GPL-3.0-only.
</details>

---

## 🧾 Credits

- **NikOverflow** — ExploitPreventer
- **tufkan1 / Aurick** — OpSec
- **Aizistral** — No-Chat-Restrictions
- **6b6t** — AnarchyMod

## 📜 License

[GPL-3.0-only](LICENSE).
