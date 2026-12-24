# Third-party notices

AntiMojangPlus is licensed under GPL-3.0-only (see `LICENSE`).

It merges and derives from these projects:

- **ExploitPreventer** — translation/keybind protection, local HTTP block, pack cache
  isolation, shader strip, language-only pack wrapper.
- **OpSec Community Edition** — anti-fingerprinting, channel and known-pack filtering,
  pack strip, chat signing, telemetry control, account manager.
- **No-Chat-Restrictions** — name-ban gate, chat and telemetry flag model.
- **AnarchyMod** (offline 9b9t fork) — offline domain allowlist.

Bundled at runtime (JiJ):

- **MixinSquared** (`com.github.bawnorton.mixinsquared:mixinsquared-fabric`,
  LGPL-3.0-or-later) — used to cancel Meteor Client's keybind mixin when Meteor is
  installed.

Build and test dependencies (not bundled):

- **Gson** (Apache-2.0) — tests use a local copy from the Gradle cache or Maven Central.
- **Fabric Loader, Fabric API, Fabric Language Kotlin tooling, Loom, Stonecutter** —
  build tooling and runtime dependencies under their respective licenses.
- **Mod Menu** (MIT) — optional integration, compile-time only.

No code or assets from these projects are claimed as original work of the
AntiMojangPlus contributors.
