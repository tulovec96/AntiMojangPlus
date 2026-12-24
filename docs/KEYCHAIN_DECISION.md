# Keychain decision (PRIV-02)

## Status

Not implemented in 1.0.2. Account tokens stay in
`config/antimojangplus-accounts.json` with best-effort owner-only permissions on
POSIX systems. The UI warns about this on first open of the Accounts tab, can open
the config folder, and can delete all saved accounts.

## Why not in 1.0.2

- A Java keychain library (for example `keyring` / `credential-window`) adds a native
  dependency that must be bundled or downloaded, and behaves differently on Windows,
  macOS and Linux desktops. That conflicts with the small, offline, single-jar aim and
  with the 13-target build matrix.
- Calling OS commands (`security` on macOS, `cmdkey`/PowerShell on Windows,
  `secret-tool` on Linux) from the game process is fragile, leaks the token in process
  arguments (Windows `cmdkey`, Linux `secret-tool` stdin is fine but optional packages
  vary), and is easy to get wrong on servers or minimal desktops without a keyring.
- A wrong keychain implementation that silently falls back to plain text gives a false
  sense of safety.

## Chosen path for a future release

1. Add a `tokenStorage` setting with values `file` (default) and `system`.
2. On Windows use the Credential Manager through JNA (`advapi32` `CredWriteW` /
   `CredReadW`), which is already available as a transitive Minecraft dependency on
   Windows and avoids process arguments.
3. On macOS use the `security` command through stdin arguments or JNA Security
   framework; document that the login keychain must be unlocked.
4. On Linux use `secret-tool` (libsecret) when present; otherwise keep the file store
   and tell the user.
5. Store only the refresh and access token in the keychain; keep account metadata
   (username, UUID, type) in the JSON file.
6. Add tests for the JSON fallback and a manual test checklist entry for each OS.

Until then, the plain-text store is documented, warned about in the UI, and excluded
from logs and diagnostics by the redaction layer.
