#!/usr/bin/env python3
"""Lightweight style check run in CI (ARCH-03).

Rules (kept small and deterministic so they never block on taste):
- Java and JSON source files use LF line endings
- Java files contain no tab characters and no trailing whitespace
- Java files end with a newline
- every securitylang JSON file is valid UTF-8 JSON object with the same key set as en_us
"""
import json
import os
import sys

ROOTS = ["src/client/java", "src/main/resources/assets/antimojangplus/securitylang"]


def main():
    errors = []
    java_files = []
    for root in ROOTS:
        for dirpath, _dirs, files in os.walk(root):
            for name in files:
                path = os.path.join(dirpath, name)
                if name.endswith(".java"):
                    java_files.append(path)
                elif name.endswith(".json"):
                    if "\r" in open(path, "rb").read().decode("utf-8", "replace"):
                        errors.append(path + ": CRLF line endings")
        # end for
    # end for

    for path in java_files:
        data = open(path, "rb").read()
        if b"\r" in data:
            errors.append(path + ": CRLF line endings")
        text = data.decode("utf-8", "replace")
        if "\t" in text:
            errors.append(path + ": tab character")
        lines = text.split("\n")
        for i, line in enumerate(lines, 1):
            if line != line.rstrip(" \t"):
                errors.append("%s:%d: trailing whitespace" % (path, i))
                break
        if not text.endswith("\n"):
            errors.append(path + ": missing final newline")

    lang_dir = "src/main/resources/assets/antimojangplus/securitylang"
    if os.path.isdir(lang_dir):
        base_keys = None
        for name in sorted(os.listdir(lang_dir)):
            if not name.endswith(".json"):
                continue
            path = os.path.join(lang_dir, name)
            try:
                with open(path, encoding="utf-8") as f:
                    data = json.load(f)
            except Exception as e:
                errors.append("%s: invalid JSON (%s)" % (path, e))
                continue
            if not isinstance(data, dict):
                errors.append(path + ": root is not an object")
                continue
            if name == "en_us.json":
                base_keys = set(data.keys())
            elif base_keys is not None:
                missing = base_keys - set(data.keys())
                extra = set(data.keys()) - base_keys
                if missing:
                    errors.append("%s: missing %d keys (e.g. %s)" % (path, len(missing), sorted(missing)[0]))
                if extra:
                    errors.append("%s: %d unknown keys" % (path, len(extra)))

    if errors:
        for e in errors:
            print("STYLE FAIL: " + e)
        print("STYLE: %d problem(s)" % len(errors))
        return 1
    print("STYLE: OK (%d Java files checked)" % len(java_files))
    return 0


if __name__ == "__main__":
    sys.exit(main())
