#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
"""Package complete corresponding source without Git metadata or local secrets."""
import argparse
import hashlib
import pathlib
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--output", required=True)
args = parser.parse_args()
out = pathlib.Path(args.output).expanduser().resolve()
directories = {"app", "native", "tools", "test-results", "docs", ".github"}
root_files = {"README.md", "LICENSE", "COPYING", "NOTICE", "UPSTREAM.txt",
              "CONTRIBUTING.md", "CHANGELOG.md", ".gitignore", ".gitattributes"}
forbidden_suffixes = {".keystore", ".jks", ".key", ".pem", ".p12", ".pfx", ".apk",
                      ".idsig", ".prn", ".rgb", ".cups", ".o", ".so", ".dylib",
                      ".class", ".dex", ".jar", ".zip", ".log", ".pyc"}
files = []
for path in sorted(ROOT.rglob("*")):
    if not path.is_file() or path.is_symlink():
        continue
    rel = path.relative_to(ROOT)
    if not (rel.parts[0] in directories or str(rel) in root_files):
        continue
    if "__pycache__" in rel.parts or path.suffix.lower() in forbidden_suffixes or path.name.startswith(".env"):
        continue
    files.append((rel, path))
assert any(str(rel) == "native/vendor/rastertoultra.c" for rel, _ in files)
assert (ROOT / "LICENSE").read_bytes() == (ROOT / "app/src/main/assets/COPYING").read_bytes()
assert (ROOT / "NOTICE").read_bytes() == (ROOT / "app/src/main/assets/NOTICE.txt").read_bytes()
out.parent.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as archive:
    hashes = []
    for rel, path in files:
        data = path.read_bytes()
        archive.writestr("pronto100-android/" + rel.as_posix(), data)
        hashes.append(hashlib.sha256(data).hexdigest() + "  " + rel.as_posix())
    archive.writestr("pronto100-android/SOURCE-SHA256SUMS", "\n".join(hashes) + "\n")
print(f"{out}: {len(files)} source files; SHA-256 {hashlib.sha256(out.read_bytes()).hexdigest()}")
