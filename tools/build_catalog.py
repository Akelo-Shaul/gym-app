#!/usr/bin/env python3
"""Writes the exercise list of the app from a checkout of talktofit-3d-exercises.

    python3 tools/build_catalog.py <checkout>

The library has no equipment and does not say what to log, so both are worked out here from the id of the exercise.
"""
import collections
import json
import re
import sys
from pathlib import Path

TARGET = Path(__file__).resolve().parent.parent / "shared/src/commonMain/composeResources/files/exercises.json"

# The first rule that fits wins.
EQUIPMENT = [
    ("CARDIO", r"treadmill|cycling|steady-state|assault-bike|elliptical|arc-trainer|stair-climber|versaclimber|rowing|ski-erg|"
               r"(long|tempo|trail)-run|running-(intervals|cooldown)|hill-climb|^hiking|swim"),
    ("SUSPENSION", r"^suspension"),
    ("BARBELL", r"^barbell"),
    ("MACHINE", r"machine|lever|hammer-strength|pec-deck|pendulum|leg-press|calf-press|hack-squat$|leg-curl$|captains-chair|narrow-pulldown|lat-pulldown|"
                r"iso-lateral|glute-kickback|reverse-hyper"),
    ("CABLE", r"cable|pallof|bayesian|triceps?-pushdown|straight-bar-bench-mid-row|chop|single-arm-tricep-extension"),
    ("KETTLEBELL", r"kettlebell"),
    ("DUMBBELL", r"dumbbell|goblet|arnold|zottman|spider-curl|tate-press|hammer-curl|devil-press|man-maker|floor-press|lateral-raise-to-front|"
                 r"front-raise-and-pullover|incline-lateral-raise|lying-single-arm-lateral|loaded-wrist|forearm-pronation|cuban|anti-gravity"),
    ("BARBELL", r"barbell|ez-bar|deadlift(?!-hamstring)|squat-(zercher)|zercher|front-squat|pause-squat|belt-squat|good-mornings|pendlay|yates|skullcrusher|landmine|"
                r"meadows|t-bar|seal-row|z-press|behind-the-neck|bradford|jm-press|clean|snatch|jerk|b-stance-hip-thrust|trap-bar|overhead-hold"),
    ("BAND", r"^band|banded|^band-"),
    ("OTHER", r"plate|medicine|wall-ball|battle|sled|rope$|stability-ball|foam|wrist-roller|backpack|towel|slider|broomstick|box|step"),
]
FIXES = {
    "hamstring-curl": "MACHINE", "anti-gravity-press": "BARBELL", "press-sit-up": "BARBELL", "front-raise-and-pullover": "BARBELL",
    "spider-curl": "BARBELL", "front-foot-elevated-split-squat": "DUMBBELL", "single-arm-tricep-extension": "DUMBBELL",
    "goblet-squat-prying-hold": "KETTLEBELL", "prying-goblet-squat": "KETTLEBELL", "side-plank-lateral-raise": "DUMBBELL",
    "walking-lunge-with-twist": "OTHER",
    "bodyweight-deadlift": "BODYWEIGHT", "barbell-box-squats": "BARBELL", "seated-leg-curl": "MACHINE", "nordic-hamstring-curl": "BODYWEIGHT",
    "towel-slide-leg-curl": "OTHER", "band-leg-curl": "BAND", "dumbbell-leg-curl": "DUMBBELL", "single-leg-slider-leg-curl": "OTHER",
    "stability-ball-leg-curl": "OTHER", "single-legged-romanian-deadlifts": "BODYWEIGHT", "romanian-deadlift-hamstring-sweeps": "BODYWEIGHT",
    "barbell-hack-squat": "BARBELL", "band-romanian-deadlift": "BAND", "floor-press": "DUMBBELL", "squat-to-calf-raise": "BODYWEIGHT",
    "seated-calf-raise": "DUMBBELL", "eccentric-nordic-assisted": "BODYWEIGHT", "back-extension": "MACHINE", "ski-erg": "CARDIO",
    "cable-single-leg-laying-leg-curl": "CABLE", "band-wood-chopper": "BAND", "band-lateral-raise": "BAND", "reverse-hack-squat": "MACHINE",
    "band-single-arm-lateral-raise": "BAND", "band-assisted-pull-up": "BAND", "parallel-bar-dips": "BODYWEIGHT", "jumping-jack": "BODYWEIGHT",
    "weighted-pull-ups": "BODYWEIGHT", "leaning-cable-lateral-raise": "CABLE", "cable-crossover-rear-delt-fly": "CABLE",
    "bodyweight-step-up": "BODYWEIGHT", "step-up-with-knee-drive": "BODYWEIGHT", "single-leg-step-down": "BODYWEIGHT", "bodyweight-box-squat": "BODYWEIGHT",
    "backpack-row": "OTHER", "towel-doorframe-row": "OTHER", "machine-goblet-sissy-squat": "MACHINE", "dead-bug-weighted": "DUMBBELL",
    "weighted-parallel-bar-straight-leg-raise": "BODYWEIGHT", "hip-hinge-speed-romanian-deadlift": "BARBELL", "single-arm-landmine-press": "BARBELL",
    "cuban-press": "BARBELL", "medicine-ball-throw": "OTHER", "band-pullover": "BAND", "kettlebell-single-arm-row": "KETTLEBELL", "push-up-plus": "BODYWEIGHT",
}
HOLD = re.compile(r"plank|-hold|hold-|^wall-sit|hang$|isometric|stretch(?!-assisted)|balance$|carry|test-hip|carries|body-saw|bear-crawl|"
                  r"mountain-climber|battle-ropes|shadow|jump-rope|high-knees|lunge-sprint|sled|plate-pinch|thomas-test|copenhagen|wrist-roller|jumping-jack")
WEIGHTED = {"MACHINE", "CABLE", "KETTLEBELL", "DUMBBELL", "BARBELL"}
WEIGHTED_IDS = {"plate-front-raise", "plate-forward-lunge", "machine-assisted-pull-up", "medicine-ball-throw", "wall-ball", "weighted-pull-ups", "backpack-row",
                "backpack-curls", "walking-lunge-with-twist", "weighted-parallel-bar-straight-leg-raise"}
NO_WEIGHT = {"captains-chair-knee-raise", "back-extension", "machine-back-extension", "reverse-hyperextension", "machine-45-degree-back-extension"}


def equipment(i):
    if i in FIXES:
        return FIXES[i]
    return next((name for name, rule in EQUIPMENT if re.search(rule, i)), "BODYWEIGHT")


def log(i, gear):
    if gear == "CARDIO":
        return "DISTANCE"
    if HOLD.search(i):
        return "TIME"
    return "WEIGHT" if (gear in WEIGHTED and i not in NO_WEIGHT) or i in WEIGHTED_IDS else "REPS"


def main(source):
    out = []
    for e in json.loads((Path(source) / "data/catalog.json").read_text()):
        gear = equipment(e["id"])
        out.append({"id": e["id"], "name": e["name"], "equipment": gear, "log": log(e["id"], gear), "muscles": e["muscles"], "mistakes": e["mistakes"]})
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    TARGET.write_text("[\n" + ",\n".join(json.dumps(e, ensure_ascii=False, separators=(",", ":")) for e in out) + "\n]\n")
    groups = collections.defaultdict(list)
    for e in out:
        groups[e["equipment"], e["log"]].append(e["id"])
    for key, ids in sorted(groups.items()):
        print(*key, len(ids), " ".join(ids))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    main(sys.argv[1])
