#!/usr/bin/env python3
"""Validate built Fabric jars before publish (TEST-02, CI-03).

Checks, for every jar in the given directory:
- jar count equals the expected target count (13 by default)
- file name matches antimojangplus-fabric-<range>+v<version>.jar
- fabric.mod.json has id antimojangplus, matching version, license, icon, mixins
- every mixin class listed in the mixin config exists in the jar
- icon asset and license file exist in the jar
- no dev files (.java, src/, versions/) are packaged
"""
import argparse
import glob
import json
import os
import re
import sys
import zipfile


def fail(msg):
    print("FAIL: " + msg)
    return 1


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default="dist")
    ap.add_argument("--version", default=None)
    ap.add_argument("--expected", type=int, default=13)
    args = ap.parse_args()

    version = args.version
    if not version:
        with open("gradle.properties", encoding="utf-8") as f:
            for line in f:
                if line.startswith("mod_version="):
                    version = line.split("=", 1)[1].strip()
                    break
    if not version:
        return fail("could not read mod_version")

    jars = sorted(glob.glob(os.path.join(args.dir, "antimojangplus-fabric-*+v*.jar")))
    jars = [j for j in jars if not j.endswith("-sources.jar")]
    if len(jars) != args.expected:
        return fail("expected %d jars, found %d: %s" % (args.expected, len(jars), jars))

    errors = []
    seen_ranges = set()
    for jar in jars:
        name = os.path.basename(jar)
        m = re.match(r"^antimojangplus-fabric-(.+)\+v([0-9A-Za-z._-]+)\.jar$", name)
        if not m:
            errors.append("%s: bad file name" % name)
            continue
        rng, jar_version = m.group(1), m.group(2)
        if rng in seen_ranges:
            errors.append("%s: duplicate version range %s" % (name, rng))
        seen_ranges.add(rng)
        if jar_version != version:
            errors.append("%s: version %s != %s" % (name, jar_version, version))
        try:
            zf = zipfile.ZipFile(jar)
        except Exception as e:
            errors.append("%s: not a zip (%s)" % (name, e))
            continue
        with zf:
            names = set(zf.namelist())
            missing_required = False
            for required in ("fabric.mod.json", "antimojangplus.client.mixins.json"):
                if required not in names:
                    errors.append("%s: missing %s" % (name, required))
                    missing_required = True
            if missing_required:
                continue
            try:
                meta = json.loads(zf.read("fabric.mod.json").decode("utf-8"))
            except Exception as e:
                errors.append("%s: bad fabric.mod.json (%s)" % (name, e))
                continue
            if meta.get("id") != "antimojangplus":
                errors.append("%s: wrong mod id" % name)
            if meta.get("version") != version:
                errors.append("%s: fabric.mod.json version %s != %s" % (name, meta.get("version"), version))
            if meta.get("license") != "GPL-3.0-only":
                errors.append("%s: license is %r" % (name, meta.get("license")))
            icon = meta.get("icon")
            if not icon or icon not in names:
                errors.append("%s: icon missing in jar" % name)
            if not any(n.startswith("LICENSE") for n in names):
                errors.append("%s: LICENSE file missing" % name)
            for entry in names:
                if entry.endswith(".java") or entry.startswith("src/") or entry.startswith("versions/"):
                    errors.append("%s: dev file packaged: %s" % (name, entry))
                    break
            try:
                mixins = json.loads(zf.read("antimojangplus.client.mixins.json").decode("utf-8"))
            except Exception as e:
                errors.append("%s: bad mixin config (%s)" % (name, e))
                continue
            pkg = mixins.get("package", "")
            entries = []
            for key in ("mixins", "client", "server"):
                entries.extend(mixins.get(key, []))
            for entry in entries:
                clean = entry.replace(".", "/")
                path = (pkg.replace(".", "/") + "/" + clean + ".class") if pkg else clean + ".class"
                if path not in names:
                    errors.append("%s: mixin class missing: %s" % (name, entry))
            if len(entries) < 5:
                errors.append("%s: too few mixin entries (%d)" % (name, len(entries)))

    if errors:
        for e in errors:
            print("FAIL: " + e)
        return 1
    print("OK: validated %d jars for version %s (%d version ranges)" % (len(jars), version, len(seen_ranges)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
