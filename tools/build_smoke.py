#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
"""Build on-device tests. Installation and instrumentation are separate steps."""
import argparse
import pathlib
import shutil
import subprocess
import zipfile
import toolchain

parser = argparse.ArgumentParser(description=__doc__)
toolchain.add_arguments(parser)
parser.add_argument("--build-dir", required=True)
parser.add_argument("--app-build-dir", required=True, help="Contains the app's development.keystore")
args = parser.parse_args()
root = pathlib.Path(__file__).resolve().parents[1]
build = pathlib.Path(args.build_dir).expanduser().resolve()
build.mkdir(parents=True, exist_ok=True)
bt, jar, jdk, env = toolchain.paths(args)
src = root / "tools/android-smoke"

def run(*cmd):
    subprocess.run([str(c) for c in cmd], check=True, env=env)

apk = build / "smoke-unsigned.apk"
run(bt / "aapt2", "link", "-I", jar, "--manifest", src / "AndroidManifest.xml", "-o", apk)
classes = build / "classes"
if classes.exists():
    shutil.rmtree(classes)
classes.mkdir()
run(jdk / "javac", "-encoding", "UTF-8", "-source", "11", "-target", "11", "-classpath",
    jar, "-d", classes, *sorted(src.glob("*.java")))
run(jdk / "jar", "cf", build / "classes.jar", "-C", classes, ".")
run(bt / "d8", "--lib", jar, "--min-api", "26", "--output", build, build / "classes.jar")
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as archive:
    archive.write(build / "classes.dex", "classes.dex")
run(bt / "zipalign", "-f", "4", apk, build / "smoke-aligned.apk")
run(bt / "apksigner", "sign", "--ks", pathlib.Path(args.app_build_dir).resolve() / "development.keystore",
    "--ks-pass", "pass:android", "--out", build / "smoke.apk", build / "smoke-aligned.apk")
print(build / "smoke.apk")
