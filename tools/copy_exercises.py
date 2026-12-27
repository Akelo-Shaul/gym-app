#!/usr/bin/env python3
"""Copies the exercises of the free plans from a checkout of talktofit-3d-exercises into the app.

    python3 tools/copy_exercises.py <checkout>

An exercise needs its clip, body, skin and equipment. Whatever was in the folder before is replaced.
"""
import json
import re
import shutil
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
TARGET = ROOT / "app/src/main/assets/data"
PLANS = ROOT / "shared/src/commonMain/kotlin/app/gym/data/Plans.kt"


def free_exercises():
    standard = PLANS.read_text().split("private val STANDARD")[1].split("private val BUILD_UP")[0]
    return sorted(set(re.findall(r"^ +([a-z0-9-]+) \d+x\d+s? \d+$", standard, re.M)))


def clip_header(path):
    data = path.read_bytes()
    if data[:4] != b"TTF1":
        sys.exit(f"{path} is not a clip")
    return json.loads(data[8:struct.unpack_from("<I", data, 4)[0]])


def main(source, ids):
    source = Path(source) / "data"
    known = {e["id"]: e for e in json.loads((source / "catalog.json").read_text())}
    if unknown := [i for i in ids if i not in known]:
        sys.exit(f"Not in the catalog: {', '.join(unknown)}")
    files = {"skins/male.jpg", "skins/female.jpg", "equipment/gym3d-LICENSE.txt"}
    for i in ids:
        for sex in ("male", "female"):
            clip = f"clips/{i}-{sex}.bin"
            header = clip_header(source / clip)
            equipment = [header.get("prop"), header.get("stationary"), *header.get("rigid", [])]
            equipment += [piece[0] for piece in header.get("pieces", [])]
            files.add(clip)
            for shared in [f"rigs/{header['rig']}"] + [f"equipment/{name}" for name in equipment if name]:
                files |= {f"{shared}.json", f"{shared}.bin"}
    shutil.rmtree(TARGET, ignore_errors=True)
    for name in sorted(files):
        (TARGET / name).parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source / name, TARGET / name)
    size = sum(f.stat().st_size for f in TARGET.rglob("*") if f.is_file())
    print(f"{len(ids)} exercises, {len(files)} files, {size / 1e6:.1f} MB")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1], free_exercises())
