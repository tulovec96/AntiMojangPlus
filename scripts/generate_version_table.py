#!/usr/bin/env python3
"""Generate the supported-version table from the per-version gradle.properties files (COMPAT-02).

Usage: python scripts/generate_version_table.py [--check README.md]
Prints a Markdown table: Minecraft | Java | Version range | Jar name
"""
import argparse
import os
import re
import sys


def parse_props(path):
    out = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            out[k.strip()] = v.strip()
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", default=None, help="Fail if the table in this file is missing or stale")
    args = ap.parse_args()

    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    settings = os.path.join(root, "settings.gradle.kts")
    versions = []
    for line in open(settings, encoding="utf-8"):
        if "versions(" in line:
            versions = re.findall(r'"([^"]+)"', line)
            break
    mod_version = parse_props(os.path.join(root, "gradle.properties")).get("mod_version", "?")
    rows = ["| Minecraft | Java | Version range | Jar name |", "|---|---|---|---|"]
    for v in versions:
        props = parse_props(os.path.join(root, "versions", v, "gradle.properties"))
        mc = props.get("minecraft_version", v)
        rng = props.get("minecraft_version_range", "?")
        java_v = "25" if v.startswith("26.") else "21"
        suffix = props.get("version_suffix", v)
        jar = "antimojangplus-fabric-%s+v%s.jar" % (suffix, mod_version)
        rows.append("| %s | %s | `%s` | `%s` |" % (mc, java_v, rng, jar))
    table = "\n".join(rows)
    if args.check:
        readme = open(os.path.join(root, args.check), encoding="utf-8").read() if not os.path.isabs(args.check) else open(args.check, encoding="utf-8").read()
        if table not in readme:
            print("Version table in %s is missing or stale. Generated table:\n%s" % (args.check, table))
            return 1
        print("Version table is up to date (%d versions)." % len(versions))
        return 0
    print(table)
    return 0


if __name__ == "__main__":
    sys.exit(main())
