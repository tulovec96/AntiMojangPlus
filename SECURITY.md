# Security policy

## Reporting a vulnerability

Do not open a public issue for a bypass or a token leak. Use GitHub's private
vulnerability reporting on this repository (Security tab, "Report a vulnerability"),
or contact the maintainer through the GitHub profile linked in the README.

Include:

- mod version and Minecraft version (see the supported versions table)
- what the server or attacker can do
- steps to reproduce or a minimal packet / resource pack sample
- whether the issue is in a guard, a mixin, the config parser, or account storage

You should get an answer within 7 days.

## Scope

In scope:

- bypass of translation/keybind protection, URL/local address checks, pack cache
  isolation, shader/font strip, channel or known-pack filtering
- rate limit or memory exhaustion in packet handling
- secret leaks in logs, diagnostics export, or error messages
- config migration/validation issues that lose data or accept bad input

Out of scope:

- servers detecting a modded client through ordinary gameplay or latency
- anything that needs OS-level access or a modified launcher
- account tokens stored in plain text in the config folder (documented behavior;
  the UI shows a warning and can delete the file)
- vulnerabilities in Minecraft, Fabric, or other mods

## Supported versions

The latest release on the `main` branch is supported. Older releases get fixes only
when the issue is critical.

## Safe mode

If the game did not shut down cleanly, the next start enables safe mode (all
protections paused for that session) and logs the self-test result. Exit safe mode
from the Dashboard tab or with `/amp panic`.
