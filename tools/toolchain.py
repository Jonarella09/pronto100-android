# SPDX-License-Identifier: GPL-2.0-or-later
"""Shared Android build-tool discovery; no downloads are performed."""
import os
import pathlib
import platform
import shutil

def sdk_default():
    fallback = "Library/Android/sdk" if platform.system() == "Darwin" else "Android/Sdk"
    return os.environ.get("ANDROID_HOME", os.environ.get("ANDROID_SDK_ROOT", str(pathlib.Path.home() / fallback)))

def jdk_default():
    if os.environ.get("JAVA_HOME"):
        return os.environ["JAVA_HOME"]
    studio = pathlib.Path("/Applications/Android Studio.app/Contents/jbr/Contents/Home")
    if studio.exists():
        return str(studio)
    javac = shutil.which("javac")
    return str(pathlib.Path(javac).resolve().parents[1]) if javac else ""

def add_arguments(parser):
    parser.add_argument("--sdk", default=sdk_default())
    parser.add_argument("--jdk", default=jdk_default())
    parser.add_argument("--platform", default="android-35")
    parser.add_argument("--build-tools", default="36.0.0")

def paths(args):
    sdk = pathlib.Path(args.sdk).expanduser().resolve()
    jdk = pathlib.Path(args.jdk).expanduser().resolve()
    bt = sdk / "build-tools" / args.build_tools
    jar = sdk / "platforms" / args.platform / "android.jar"
    for required in [bt / "aapt2", bt / "d8", bt / "apksigner", jar, jdk / "bin/javac"]:
        if not required.exists():
            raise SystemExit(f"Missing build prerequisite: {required}")
    env = os.environ.copy()
    env["JAVA_HOME"] = str(jdk)
    env["PATH"] = str(jdk / "bin") + os.pathsep + env["PATH"]
    return bt, jar, jdk / "bin", env
