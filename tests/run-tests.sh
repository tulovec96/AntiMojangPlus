#!/usr/bin/env bash
# Compiles and runs the standalone security-core tests with the local JDK.
# No Minecraft or Gradle dependency is required.
set -euo pipefail
cd "$(dirname "$0")/.."

SRC="src/client/java"
OUT="tests/build"
rm -rf "$OUT"
mkdir -p "$OUT"

javac -d "$OUT" \
  "$SRC/com/antimojangplus/utilities/InputValidator.java" \
  "$SRC/com/antimojangplus/server_access/DomainAllowlist.java" \
  "$SRC/com/antimojangplus/network/RateLimiter.java" \
  "$SRC/com/antimojangplus/monitoring/AbuseTracker.java" \
  "$SRC/com/antimojangplus/core/security/SecurityDecision.java" \
  "$SRC/com/antimojangplus/core/security/SecurityModule.java" \
  "$SRC/com/antimojangplus/permissions/PermissionService.java" \
  tests/SecurityCoreTests.java

java -cp "$OUT" SecurityCoreTests
