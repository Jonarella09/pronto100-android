#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
"""Build with the Android SDK, NDK and JDK, without Gradle or downloads."""
import argparse
import concurrent.futures
import os
import pathlib
import platform
import shutil
import subprocess
import xml.etree.ElementTree as ET
import zipfile
import toolchain

ROOT = pathlib.Path(__file__).resolve().parents[1]
TARGETS = {
    "arm64-v8a": "aarch64-linux-android26-clang",
    "armeabi-v7a": "armv7a-linux-androideabi26-clang",
    "x86": "i686-linux-android26-clang",
    "x86_64": "x86_64-linux-android26-clang",
}
parser = argparse.ArgumentParser(description=__doc__)
toolchain.add_arguments(parser)
parser.add_argument("--ndk", default=os.environ.get("ANDROID_NDK_HOME"))
parser.add_argument("--build-dir", required=True)
parser.add_argument("--output-dir", default=str(ROOT / "dist"))
parser.add_argument("--keystore", help="Existing signing key; kept outside the source tree")
parser.add_argument("--key-alias", default="pronto-development")
parser.add_argument("--store-pass-env", default="PRONTO_KEYSTORE_PASSWORD")
parser.add_argument("--key-pass-env", default="PRONTO_KEY_PASSWORD")
parser.add_argument("--host", action="store_true", help="Build a macOS reference-test library only")
parser.add_argument("--abis", nargs="+", choices=list(TARGETS), default=list(TARGETS))
args = parser.parse_args()
build = pathlib.Path(args.build_dir).expanduser().resolve()
build.mkdir(parents=True, exist_ok=True)

def run(*cmd, env=None):
    print("+", str(cmd[0]), flush=True)
    subprocess.run([str(c) for c in cmd], check=True, env=env)

native = ROOT / "native"
vendor = native / "vendor"
names = [
    "rastertoultra.c", "colour-profiles/magiox.c", "colour-profiles/magir2x.c",
    "colour-profiles/magiry.c", "colrmtch.c", "commandmb1.c", "command_helper.c",
    "crc32.c", "magencd.c", "rp2mag.c", "utils.c", "rp2mag_encode.c",
]
flags = [
    "-O2", "-fwrapv", "-fPIC", "-Wno-deprecated-declarations", "-Wno-format",
    "-Wno-incompatible-pointer-types", "-I" + str(native / "shim"), "-I" + str(vendor),
    "-ffile-prefix-map=" + str(ROOT) + "=.", "-fdebug-prefix-map=" + str(ROOT) + "=.",
]
host_sdk = []
if args.host:
    if platform.system() != "Darwin":
        parser.error("--host currently supports macOS only")
    # This installed SDK avoids a linker issue on the original reference machine.
    known_sdk = pathlib.Path("/Library/Developer/CommandLineTools/SDKs/MacOSX26.5.sdk")
    if known_sdk.exists():
        host_sdk = ["-isysroot", str(known_sdk)]
    flags += host_sdk
else:
    if not args.ndk:
        parser.error("--ndk or ANDROID_NDK_HOME is required")
    host_tag = {"Darwin": "darwin-x86_64", "Linux": "linux-x86_64"}.get(platform.system())
    if not host_tag:
        parser.error("Use macOS or Linux (Windows users can use WSL2)")
    compiler_dir = pathlib.Path(args.ndk).expanduser().resolve() / "toolchains/llvm/prebuilt" / host_tag / "bin"
    if not (compiler_dir / "clang").exists():
        parser.error("NDK compiler directory does not exist: " + str(compiler_dir))

def compile_native(abi):
    compiler = "clang" if abi == "host" else compiler_dir / TARGETS[abi]
    directory = build if abi == "host" else build / abi
    directory.mkdir(exist_ok=True)
    objects = []
    for name in names:
        obj = directory / (pathlib.Path(name).stem + ".o")
        objects.append(obj)
        run(compiler, *flags, "-include", native / "output.h", "-Dmain=magicard_filter_main",
            "-c", vendor / name, "-o", obj)
    obj = directory / "adapter.o"
    objects.append(obj)
    run(compiler, *flags, "-c", native / "adapter.c", "-o", obj)
    library = directory / ("libpronto.dylib" if abi == "host" else "libpronto.so")
    linker = [] if abi == "host" else [
        "-Wl,-soname,libpronto.so", "-Wl,-z,max-page-size=16384",
        "-Wl,-z,common-page-size=16384", "-Wl,--no-undefined",
    ]
    run(compiler, "-shared", *objects, *host_sdk, "-lm", "-pthread", *linker, "-o", library)
    return library

if args.host:
    print(compile_native("host"))
    raise SystemExit

bt, jar, jdk, env = toolchain.paths(args)
with concurrent.futures.ThreadPoolExecutor(max_workers=min(4, len(args.abis))) as pool:
    libraries = dict(zip(args.abis, pool.map(compile_native, args.abis)))
if "arm64-v8a" in libraries:
    shutil.copyfile(libraries["arm64-v8a"], build / "libpronto.so")

app = ROOT / "app/src/main"
compiled = build / "resources.zip"
apk = build / "unsigned.apk"
run(bt / "aapt2", "compile", "--dir", app / "res", "-o", compiled)
gen = build / "generated"
if gen.exists():
    shutil.rmtree(gen)
gen.mkdir()
run(bt / "aapt2", "link", "-o", apk, "-I", jar, "--manifest", app / "AndroidManifest.xml",
    "--java", gen, "-A", app / "assets", compiled)
classes = build / "classes"
if classes.exists():
    shutil.rmtree(classes)
classes.mkdir()
run(jdk / "javac", "-encoding", "UTF-8", "-source", "11", "-target", "11", "-classpath",
    jar, "-d", classes, *sorted((app / "java").rglob("*.java")), *sorted(gen.rglob("*.java")))
classjar = build / "classes.jar"
run(jdk / "jar", "cf", classjar, "-C", classes, ".")
run(bt / "d8", "--lib", jar, "--min-api", "26", "--output", build, classjar, env=env)
with zipfile.ZipFile(apk, "a", zipfile.ZIP_DEFLATED) as archive:
    archive.write(build / "classes.dex", "classes.dex")
    for abi, library in libraries.items():
        archive.write(library, "lib/" + abi + "/libpronto.so")
aligned = build / "aligned.apk"
run(bt / "zipalign", "-f", "-P", "16", "4", apk, aligned)

key = pathlib.Path(args.keystore).expanduser().resolve() if args.keystore else build / "development.keystore"
sign_env = env.copy()
if args.keystore:
    if not key.is_file():
        parser.error("Signing key does not exist: " + str(key))
    if args.store_pass_env not in sign_env:
        parser.error("Set the signing password environment variable: " + args.store_pass_env)
else:
    sign_env.setdefault(args.store_pass_env, "android")
if args.key_pass_env not in sign_env:
    sign_env[args.key_pass_env] = sign_env[args.store_pass_env]
if not key.exists():
    run(jdk / "keytool", "-genkeypair", "-keystore", key,
        "-storepass:env", args.store_pass_env, "-keypass:env", args.key_pass_env,
        "-alias", args.key_alias, "-dname", "CN=Pronto Direct Development",
        "-keyalg", "RSA", "-keysize", "2048", "-validity", "3650", env=sign_env)
version = ET.parse(app / "AndroidManifest.xml").getroot().attrib["{http://schemas.android.com/apk/res/android}versionName"]
outdir = pathlib.Path(args.output_dir).expanduser().resolve()
outdir.mkdir(parents=True, exist_ok=True)
suffix = "universal" if len(libraries) == len(TARGETS) else "-".join(args.abis)
out = outdir / ("Pronto-Direct-" + version + "-" + suffix + ".apk")
run(bt / "apksigner", "sign", "--ks", key, "--ks-key-alias", args.key_alias,
    "--ks-pass", "env:" + args.store_pass_env, "--key-pass", "env:" + args.key_pass_env,
    "--out", out, aligned, env=sign_env)
run(bt / "apksigner", "verify", "--verbose", out, env=env)
print(out)
