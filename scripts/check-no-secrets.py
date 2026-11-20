#!/usr/bin/env python3
"""Fails if an API key or other secret credential is found in a built APK (Milestone 12, rule: never
embed keys in the app). Scans every file in the APK, and optionally source folders, for well-known
key shapes. Usage: scripts/check-no-secrets.py app.apk [more/paths ...]"""
import os
import re
import sys
import zipfile

PATTERNS = {
    "OpenAI-style key": rb"sk-[A-Za-z0-9_-]{20,}",
    "Anthropic-style key": rb"sk-ant-[A-Za-z0-9_-]{20,}",
    "Google API key": rb"AIza[0-9A-Za-z_-]{35}",
    "AWS access key": rb"AKIA[0-9A-Z]{16}",
    "JSON web token (e.g. a Supabase key)": rb"eyJ[A-Za-z0-9_-]{15,}\.eyJ[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]{10,}",
    "Private key block": rb"-----BEGIN [A-Z ]*PRIVATE KEY-----",
    "Slack token": rb"xox[baprs]-[A-Za-z0-9-]{10,}",
    "GitHub token": rb"gh[pousr]_[A-Za-z0-9]{30,}",
    "Bearer token in text": rb"Bearer\s+[A-Za-z0-9._-]{24,}",
    "Named secret with a value": rb"(?i)(api[_-]?key|secret[_-]?key|service[_-]?role)[\"'\s:=]{1,4}[A-Za-z0-9._-]{24,}",
}
SKIP_DIRS = {".git", "build", ".gradle", "node_modules", ".idea"}
SKIP_FILES = {"check-no-secrets.py", "handler.test.js", "AiTest.kt"}  # tests and this script name fake key shapes


def scan(name: str, data: bytes, found: list) -> None:
    for label, pattern in PATTERNS.items():
        for match in re.finditer(pattern, data):
            found.append(f"{name}: {label}: {match.group(0)[:12].decode('latin-1')}...")


def main(args: list) -> int:
    found: list = []
    scanned = 0
    for target in args:
        if target.endswith((".apk", ".aab", ".zip")):
            with zipfile.ZipFile(target) as z:
                for info in z.infolist():
                    scan(f"{os.path.basename(target)}!{info.filename}", z.read(info), found)
                    scanned += 1
        else:
            for root, dirs, files in os.walk(target):
                dirs[:] = [d for d in dirs if d not in SKIP_DIRS]
                for f in files:
                    if f in SKIP_FILES or f.endswith((".webp", ".png", ".ogg", ".ttf", ".db", ".jar", ".keystore")):
                        continue
                    path = os.path.join(root, f)
                    try:
                        scan(path, open(path, "rb").read(), found)
                        scanned += 1
                    except OSError:
                        pass
    if found:
        print("FAIL: possible secrets found:", *found, sep="\n  ", file=sys.stderr)
        return 1
    print(f"PASS: no API keys or secret credentials found ({scanned} files checked).")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
