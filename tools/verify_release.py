#!/usr/bin/env python3
"""
Самопроверка релиза перед публикацией OTA.

Запускается в CI после сборки APK и падает (exit 1), если:
  * APK не существует или пустой;
  * manifest.json невалиден или в нём нет обязательных полей;
  * SHA-256 в манифесте не совпадает с реальным файлом;
  * versionCode в манифесте не больше, чем требуется для обновления.

Использование:
    python3 tools/verify_release.py dist/ota/manifest.json dist/ota/*.apk
"""
from __future__ import annotations

import glob
import hashlib
import json
import os
import sys


def sha256(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main(argv: list[str]) -> int:
    if len(argv) < 2:
        print("usage: verify_release.py <manifest.json> <apk>", file=sys.stderr)
        return 2

    manifest_path = argv[1]
    apk_paths = argv[2:] or glob.glob(os.path.join(os.path.dirname(manifest_path), "*.apk"))

    if not os.path.exists(manifest_path):
        print(f"FAIL: манифест не найден: {manifest_path}")
        return 1

    with open(manifest_path, encoding="utf-8") as f:
        try:
            manifest = json.load(f)
        except json.JSONDecodeError as e:
            print(f"FAIL: manifest.json невалиден: {e}")
            return 1

    required = ["version", "versionCode", "apkUrl", "sha256", "size"]
    missing = [k for k in required if k not in manifest]
    if missing:
        print(f"FAIL: в манифесте нет полей: {missing}")
        return 1

    if not str(manifest["apkUrl"]).startswith("https://"):
        print("FAIL: apkUrl должен быть https://")
        return 1

    if not apk_paths:
        print("FAIL: APK не найден")
        return 1

    ok = True
    for apk in apk_paths:
        size = os.path.getsize(apk)
        digest = sha256(apk)
        print(f"{apk}: {size} байт, sha256={digest}")

        if size == 0:
            print("  FAIL: пустой файл")
            ok = False
            continue

        if digest != manifest["sha256"]:
            print(f"  FAIL: sha256 не совпадает с манифестом ({manifest['sha256']})")
            ok = False

        if int(manifest["size"]) != size:
            print(f"  WARN: размер в манифесте ({manifest['size']}) != реального ({size})")

    if int(manifest["versionCode"]) <= 0:
        print("FAIL: versionCode должен быть > 0")
        ok = False

    print("OK: релиз согласован" if ok else "FAIL: релиз НЕ согласован")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main(sys.argv))
