#!/usr/bin/env python3
"""Build and sign the Google Play bundle using the macOS login Keychain."""

import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / "app/build"
KEYSTORE = Path.home() / "StudioProjects/Keys/redd.jks"
ALIAS = "redd"
# Public SHA-256 fingerprint of the upload certificate used for 1.0.2.
UPLOAD_SHA256 = "9999213348e6f09018c477d117c1527c7bd4cc97122c4f2a40d118fff4b20a72"


def sign_bundle(bundle, output):
    if output.exists():
        raise SystemExit(f"Refusing to overwrite {output}")
    if not KEYSTORE.is_file():
        raise SystemExit(f"Missing keystore: {KEYSTORE}")

    # Keep the password out of arguments, environment variables and files.
    password = subprocess.check_output([
        "/usr/bin/security", "find-generic-password",
        "-s", str(KEYSTORE), "-a", ALIAS, "-w",
    ])
    store = ["-keystore", str(KEYSTORE), "-storepass:file", "/dev/stdin"]
    certificate = subprocess.check_output(
        ["keytool", "-exportcert", *store, "-alias", ALIAS], input=password
    )
    if hashlib.sha256(certificate).hexdigest() != UPLOAD_SHA256:
        raise SystemExit("Unexpected upload certificate. Signing cancelled.")

    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as directory:
        signed = Path(directory) / "signed.aab"
        subprocess.run(
            ["jarsigner", *store, "-signedjar", signed, bundle, ALIAS],
            input=password, check=True,
        )
        # Trust the pinned keystore entry and require it to sign every payload.
        subprocess.run(
            ["jarsigner", "-verify", "-strict", *store, signed, ALIAS],
            input=password, check=True,
        )
        os.link(signed, output)  # Atomic, including if another build finished first.
    print(f"Verified Google Play bundle: {output}")


def main():
    if len(sys.argv) != 1 or sys.platform != "darwin":
        raise SystemExit("Run ./scripts/sign_release.py on macOS without arguments.")
    subprocess.run(["./gradlew", ":app:bundleRelease"], cwd=ROOT, check=True)
    manifest = ET.parse(
        BUILD / "intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml"
    ).getroot()
    android = "{http://schemas.android.com/apk/res/android}"
    name = manifest.attrib[android + "versionName"]
    code = manifest.attrib[android + "versionCode"]
    if (manifest.get("package") != "net.kollnig.reddblockandroid"
            or not re.fullmatch(r"[0-9][A-Za-z0-9.+_-]*", name)
            or not code.isdecimal()):
        raise SystemExit("Unexpected release package or version.")
    sign_bundle(
        BUILD / "outputs/bundle/release/app-release.aab",
        ROOT / f"app/release/app-release-{name}-{code}.aab",
    )


if __name__ == "__main__":
    try:
        main()
    except (OSError, subprocess.CalledProcessError) as error:
        sys.exit(f"Release signing failed: {error}")
