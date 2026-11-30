#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
"""Inspect packaged ABIs, JNI exports, ELF alignment, notices and permissions."""
import argparse
import hashlib
import json
import pathlib
import platform
import subprocess
import tempfile
import zipfile
import toolchain

ROOT = pathlib.Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
toolchain.add_arguments(parser)
parser.add_argument("--apk", required=True)
parser.add_argument("--ndk", required=True)
parser.add_argument("--report")
args = parser.parse_args()
bt, _, _, env = toolchain.paths(args)
apk = pathlib.Path(args.apk).resolve()
host_tag = {"Darwin": "darwin-x86_64", "Linux": "linux-x86_64"}[platform.system()]
llvm = pathlib.Path(args.ndk).resolve() / "toolchains/llvm/prebuilt" / host_tag / "bin"

def output(*cmd):
    return subprocess.check_output([str(c) for c in cmd], text=True, env=env)

permissions = output(bt / "aapt2", "dump", "permissions", apk)
assert "android.permission.INTERNET" not in permissions, permissions
badging = output(bt / "aapt2", "dump", "badging", apk)
assert "versionName='0.3.1'" in badging and "minSdkVersion:'26'" in badging, badging
assert "targetSdkVersion:'35'" in badging, badging
output(bt / "apksigner", "verify", "--verbose", apk)
output(bt / "zipalign", "-c", "-P", "16", "4", apk)
report = {"app_version": "0.3.1", "apk_sha256": hashlib.sha256(apk.read_bytes()).hexdigest(),
          "signature_verified": True, "zip_alignment_checked": True, "internet_permission": False,
          "runtime_tested_this_release": False, "native_libraries": []}
expected = {"arm64-v8a": "AArch64", "armeabi-v7a": "ARM",
            "x86": "Intel 80386", "x86_64": "Advanced Micro Devices X86-64"}
with zipfile.ZipFile(apk) as archive, tempfile.TemporaryDirectory() as temp:
    assert archive.read("assets/COPYING") == (ROOT / "LICENSE").read_bytes()
    assert archive.read("assets/NOTICE.txt") == (ROOT / "NOTICE").read_bytes()
    names = {n for n in archive.namelist() if n.startswith("lib/") and n.endswith(".so")}
    assert names == {"lib/" + abi + "/libpronto.so" for abi in expected}, names
    for abi, machine in expected.items():
        data = archive.read("lib/" + abi + "/libpronto.so")
        library = pathlib.Path(temp) / (abi + ".so")
        library.write_bytes(data)
        assert machine in output(llvm / "llvm-readelf", "-h", library)
        symbols = output(llvm / "llvm-nm", "-D", "--defined-only", library)
        assert "Java_dev_pronto_android_NativeDriver_encode" in symbols
        loads = [line.split() for line in output(llvm / "llvm-readelf", "-lW", library).splitlines()
                 if line.strip().startswith("LOAD ")]
        alignment = min(int(line[-1], 16) for line in loads)
        assert alignment >= 16384, (abi, alignment)
        assert str(ROOT).encode() not in data, "Local source prefix leaked"
        report["native_libraries"].append({"abi": abi, "machine": machine,
            "library_sha256": hashlib.sha256(data).hexdigest(),
            "minimum_load_alignment": alignment, "jni_entry_exported": True})
if args.report:
    pathlib.Path(args.report).write_text(json.dumps(report, indent=2) + "\n")
print(json.dumps(report, indent=2))
