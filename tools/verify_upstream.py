#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-2.0-or-later
"""Verify the original archive and the exact, documented vendor adaptations."""
import argparse
import hashlib
import pathlib
import tarfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
EXPECTED = "e713162504fd3638030bee4b3c0212bb6696b5a9ea491b3bc69d73aff298f695"
PREFIX = "magicard_ltd-linux_driver-1.5.0/"
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--archive", required=True)
args = parser.parse_args()
archive = pathlib.Path(args.archive)
assert hashlib.sha256(archive.read_bytes()).hexdigest() == EXPECTED, "Archive SHA-256 mismatch"
notices = {
    "rastertoultra.c": b"/* Modified 2026-11-30 for Pronto Direct: store the timestamp through a fixed-width assignment; upstream copyright and GPL notices retained. */\r\n",
    "commandmb1.c": b"/* Modified 2026-11-30 for Pronto Direct: store the timestamp through a fixed-width assignment; upstream copyright notices retained. */\r\n",
    "debug_utils.h": b"/* Modified 2026-11-30 for Pronto Direct: verbose debug logging is opt-in so card payloads are not logged. */\r\n",
}
with tarfile.open(archive, "r:gz") as source:
    original_files = {
        m.name[len(PREFIX + "src/"):]: m
        for m in source.getmembers()
        if m.isfile() and m.name.startswith(PREFIX + "src/") and m.name != PREFIX + "src/query"
    }
    actual_files = {str(p.relative_to(ROOT / "native/vendor")): p
                    for p in (ROOT / "native/vendor").rglob("*") if p.is_file()}
    assert original_files.keys() == actual_files.keys(), "Vendor file set differs"
    for name, member in original_files.items():
        expected = source.extractfile(member).read()
        if name in ("rastertoultra.c", "commandmb1.c"):
            old = b"time((time_t *)&jobHeader.timestamp);"
            new = b"jobHeader.timestamp = (int32_t)time(NULL); /* Android: fixed-width timestamp. */"
            assert expected.count(old) == 1, name
            expected = notices[name] + expected.replace(old, new)
        elif name == "debug_utils.h":
            old = b"#define DEBUG\r\n"
            new = b"/* Android port: opt-in debug logging; card payloads must not be logged. */\r\n"
            assert expected.count(old) == 1
            expected = notices[name] + expected.replace(old, new)
        assert actual_files[name].read_bytes() == expected, "Unexpected vendor change: " + name
    ppd = source.extractfile(PREFIX + "ppd/pronto100.ppd").read()
    assert ppd == (ROOT / "app/src/main/assets/pronto100.ppd").read_bytes(), "PPD changed"
print(f"PASS: official archive SHA-256, {len(actual_files)} vendor files, three documented adaptations, exact Pronto100 PPD")
