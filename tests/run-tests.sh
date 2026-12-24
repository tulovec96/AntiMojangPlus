#!/usr/bin/env bash
# Compiles and runs the standalone pure-core tests with the local JDK.
# No Minecraft or Gradle dependency is required. Gson is taken from the Gradle
# cache when present, otherwise downloaded once from Maven Central.
set -euo pipefail
cd "$(dirname "$0")/.."

SRC="src/client/java"
OUT="tests/build"
rm -rf "$OUT"
mkdir -p "$OUT"

GSON_JAR="${GSON_JAR:-}"
if [ -z "$GSON_JAR" ]; then
  GSON_JAR="$(ls "$HOME"/.gradle/caches/modules-2/files-2.1/com.google.code.gson/gson/*/*/*.jar 2>/dev/null | head -1 || true)"
fi
if [ -z "$GSON_JAR" ] || [ ! -f "$GSON_JAR" ]; then
  GSON_JAR="$OUT/gson.jar"
  curl -fsSL -o "$GSON_JAR" \
    "https://repo1.maven.org/maven2/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar"
fi

javac -cp "$GSON_JAR" -d "$OUT" \
  "$SRC/com/antimojangplus/utilities/InputValidator.java" \
  "$SRC/com/antimojangplus/server_access/DomainAllowlist.java" \
  "$SRC/com/antimojangplus/network/RateLimiter.java" \
  "$SRC/com/antimojangplus/monitoring/AbuseTracker.java" \
  "$SRC/com/antimojangplus/core/security/SecurityDecision.java" \
  "$SRC/com/antimojangplus/core/security/SecurityModule.java" \
  "$SRC/com/antimojangplus/permissions/PermissionService.java" \
  "$SRC/com/antimojangplus/core/config/SecurityConstants.java" \
  "$SRC/com/antimojangplus/core/config/SecuritySettings.java" \
  "$SRC/com/antimojangplus/core/config/ConfigCodec.java" \
  "$SRC/com/antimojangplus/core/config/SettingsSnapshot.java" \
  "$SRC"/com/antimojangplus/core/policy/PolicyLimits.java \
  "$SRC"/com/antimojangplus/core/policy/InputSanitizer.java \
  "$SRC"/com/antimojangplus/core/policy/IpAddressPolicy.java \
  "$SRC"/com/antimojangplus/core/policy/UrlPolicy.java \
  "$SRC"/com/antimojangplus/core/policy/DnsAnswerCache.java \
  "$SRC"/com/antimojangplus/core/policy/ComponentPolicy.java \
  "$SRC"/com/antimojangplus/core/policy/Redactor.java \
  "$SRC"/com/antimojangplus/core/policy/AuditLog.java \
  "$SRC"/com/antimojangplus/core/policy/SecurityMetrics.java \
  "$SRC"/com/antimojangplus/core/policy/AdaptiveLimiter.java \
  "$SRC"/com/antimojangplus/core/policy/ServerProfile.java \
  "$SRC"/com/antimojangplus/core/policy/ServerProfiles.java \
  "$SRC"/com/antimojangplus/core/policy/SettingsPresets.java \
  "$SRC"/com/antimojangplus/core/policy/RiskWarnings.java \
  "$SRC"/com/antimojangplus/core/policy/LocalRules.java \
  "$SRC"/com/antimojangplus/core/policy/RuleTester.java \
  "$SRC"/com/antimojangplus/core/policy/DiagnosticsReport.java \
  "$SRC"/com/antimojangplus/core/policy/StartupGuard.java \
  "$SRC"/com/antimojangplus/core/policy/RotatingFileLog.java \
  "$SRC"/com/antimojangplus/core/policy/ConfigBackups.java \
  "$SRC"/com/antimojangplus/core/policy/ConfigDiff.java \
  tests/SecurityCoreTests.java

java -cp "$OUT:$GSON_JAR" SecurityCoreTests
