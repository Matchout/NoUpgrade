"""Validate the release APK using the Android tools and Python standard library."""
import hashlib
import os
import re
import subprocess
import sys
from pathlib import Path
from zipfile import ZipFile


def verify_badging(text, version_code):
    # Field spellings differ across aapt2 versions, so match the value, not the label.
    checks = {
        "minSdk 27": r"^(?:sdkVersion|minSdkVersion):'27'$",
        "targetSdk 35": r"^targetSdkVersion:'35'$",
        "package and versionCode":
            r"^package: name='com\.example\.updaterblock' versionCode='"
            + re.escape(version_code) + r"'",
    }
    missing = [label for label, pattern in checks.items()
               if not re.search(pattern, text, re.M)]
    if missing:
        print("badging checks failed: " + ", ".join(missing), file=sys.stderr)
        print("--- actual badging ---", file=sys.stderr)
        print(text, file=sys.stderr)
        print("--- end actual badging ---", file=sys.stderr)
        raise SystemExit(1)
    if "SET_CONFIG" in text or "launchable-activity:" in text:
        raise SystemExit("Unexpected configuration permission or launcher")
    print("Headless APK checks passed")



def verify_module(path):
    root = 'META-INF/xposed/'
    expected_lists = {
        'java_init.list': ['com.example.updaterblock.MainModule'],
        'scope.list': ['com.android.updater'],
    }
    expected_props = {
        'minApiVersion': '102',
        'targetApiVersion': '102',
        'staticScope': 'true',
        'autoHotReload': 'false',
        'exceptionMode': 'protective',
    }
    with ZipFile(path) as apk:
        files = apk.namelist()
        for name in (*expected_lists, 'module.prop'):
            if files.count(root + name) != 1:
                raise SystemExit(f'Expected exactly one APK entry: {root + name}')
        for name, expected in expected_lists.items():
            actual = apk.read(root + name).decode('utf-8').splitlines()
            if actual != expected:
                raise SystemExit(f'Unexpected {name}: {actual}')
        properties = dict(
            line.split('=', 1) for line in apk.read(root + 'module.prop').decode('utf-8').splitlines()
            if line and not line.startswith('#')
        )
        if properties != expected_props:
            raise SystemExit(f'Unexpected module.prop: {properties}')
    print('Xposed entry, system updater scope and API 102 metadata verified.')



def main():
    sdk = Path(os.getenv("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
    tools = sdk / "build-tools" / "37.0.0"
    apk = Path("app/build/outputs/apk/release/app-release.apk")
    subprocess.run([tools / "apksigner", "verify", "--verbose", "--print-certs", apk], check=True)
    dump = [tools / "aapt2", "dump"]
    badging = subprocess.check_output([*dump, "badging", apk], text=True)
    verify_badging(badging, os.environ["VERSION_CODE"])
    verify_module(apk)
    manifest = subprocess.check_output(
        [*dump, "xmltree", apk, "--file", "AndroidManifest.xml"], text=True
    )
    if re.search(r"E: (activity|activity-alias|receiver|service|provider)\b|SET_CONFIG", manifest):
        raise SystemExit("Unexpected manifest component or permission")
    print(hashlib.sha256(apk.read_bytes()).hexdigest(), apk)


if __name__ == "__main__":
    main()
