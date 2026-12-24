# Contributing

## Setup

- JDK 21 for Minecraft 1.20.1 – 1.21.11 targets, JDK 25 for 26.x targets
- Python 3 for test and helper scripts

Run the standalone checks without Minecraft:

```bash
bash tests/run-tests.sh
python tests/style_check.py
python scripts/generate_version_table.py --check README.md
```

Build one target:

```bash
bash ./gradlew :1.21.11:build --no-daemon
```

Build all 13 targets and validate the jars:

```bash
bash ./gradlew buildAll --no-daemon
mkdir -p dist
find versions -path "*/build/libs/antimojangplus-fabric-*+v*.jar" ! -name "*-sources.jar" -exec cp {} dist/ \;
python tests/validate_jars.py --dir dist --expected 13
```

## Rules

1. Keep pure logic in `com.antimojangplus.core.policy` or `core.config` without
   Minecraft imports so it is testable with `tests/run-tests.sh`.
2. Update `SecurityStrings` and every file in
   `src/main/resources/assets/antimojangplus/securitylang/` when you add a UI string.
3. Use Stonecutter comments (`//? if >=X { ... }`) for version-specific code and
   keep the reference version (`1.21.11`) branch active.
4. Never log account tokens, passwords, Authorization headers, hostnames or IPs.
   Use `Redactor` / `DiagnosticsReport` for anything shown or exported.
5. Add a test in `tests/SecurityCoreTests.java` for new config keys, policy checks,
   parser limits and redaction rules.
6. Do not change the four original mod folders outside `AntiMojangPlus/`.

## Commits and pull requests

- One topic per pull request.
- CI must pass: tests, style, version table, fast target build and jar validation.
- Describe what changed, how you checked it, and what was not tested in-game.
