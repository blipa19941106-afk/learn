#!/usr/bin/env python3
"""Merge data/b*.json into web/data.js and validate every entry."""
import json, glob, sys, os, re
ROOT = os.path.dirname(os.path.abspath(__file__))
AREAS = {"body", "mind", "think", "act", "people", "evidence", "revised"}
MOVE = {  # entries filed under a better home than the batch file gave them
    "exercise-depression": ("mind", "Depression"),
    "sleep-improves-mental-health": ("mind", "Wellbeing"),
}
ALSO = {  # revised findings that also belong to a subject area
    "ego-depletion": "act", "marshmallow-test": "act", "growth-mindset": "think",
    "learning-styles": "think", "brain-training": "think", "choice-overload": "think",
    "backfire-effect": "think", "stanford-prison-experiment": "people",
    "bystander-intervention": "people", "power-posing": "people",
    "stereotype-threat": "people", "candidate-genes-depression": "mind",
    "facial-feedback": "mind", "exercise-cognition": "think",
}
REQ = ["id", "a", "s", "t", "c", "f", "g", "gw", "e", "n", "m", "u", "src", "q"]
entries, seen, errors = [], set(), []
for path in sorted(glob.glob(os.path.join(ROOT, "data", "b*.json"))):
    for e in json.load(open(path, encoding="utf-8")):
        name = e.get("id", "?")
        for k in REQ:
            if k not in e or e[k] in ("", [], None):
                errors.append(f"{name}: missing {k}")
        if name in seen:
            errors.append(f"{name}: duplicate id")
        seen.add(name)
        if not re.fullmatch(r"[a-z0-9-]+", name):
            errors.append(f"{name}: bad id")
        if name in MOVE:
            e["a"], e["s"] = MOVE[name]
        if name in ALSO:
            e["x"] = ALSO[name]
        if e.get("a") not in AREAS:
            errors.append(f"{name}: bad area")
        if e.get("g") not in "ABCD":
            errors.append(f"{name}: bad grade")
        for s in e.get("src", []):
            if len(s) != 5 or not s[2] or not s[3] or not s[4] or not isinstance(s[1], int):
                errors.append(f"{name}: malformed source {s[:2]}")
        for q in e.get("q", []):
            if len(q) != 2:
                errors.append(f"{name}: malformed question")
        for k, v in e.items():
            if isinstance(v, str) and ("—" in v or "–" in v):
                errors.append(f"{name}: dash character in {k}")
        entries.append(e)
if errors:
    print("\n".join(errors)); sys.exit(1)
meta = {"checked": "2026-12-06", "count": len(entries)}
out = "window.ENTRIES=" + json.dumps(entries, ensure_ascii=False, separators=(",", ":")) + ";\nwindow.DATA_META=" + json.dumps(meta) + ";\n"
open(os.path.join(ROOT, "web", "data.js"), "w", encoding="utf-8").write(out)
by_a, by_g = {}, {}
for e in entries:
    by_a[e["a"]] = by_a.get(e["a"], 0) + 1
    by_g[e["g"]] = by_g.get(e["g"], 0) + 1
print(len(entries), "entries;", sum(len(e["src"]) for e in entries), "sources;", sum(len(e["q"]) for e in entries), "questions")
print(by_a); print(by_g); print(len(out), "bytes")
