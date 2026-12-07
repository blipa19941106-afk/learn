#!/usr/bin/env python3
"""Build the app's content file from the source data and validate it.

Reads   data/b*.json, data/c*.json   findings (short keys, see README)
        content/*.json               paths, principles, practices, concepts
Writes  app/src/main/assets/content.json     everything the app shows
        app/src/main/assets/principles.json  the small file the home-screen widget reads
Fails with a list of problems if anything is malformed or refers to a missing id.
"""
import json, glob, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CHECKED = "2026-12-07"
AREAS = [
    ["body", "Body", "Sleep, movement, food, substances, medicine, ageing"],
    ["mind", "Mind", "Mood, anxiety, emotion, therapy and what helps"],
    ["think", "Thinking", "Memory, learning, judgement and bias"],
    ["act", "Behaviour", "Habits, motivation, self-control and change"],
    ["people", "People", "Relationships, groups, persuasion, personality"],
    ["evidence", "Evidence", "How studies work, mislead and should be read"],
    ["revised", "Revised", "Myths, failed replications and reversals"],
]
AREA_IDS = {a[0] for a in AREAS}
MOVE = {
    "exercise-depression": ("mind", "Depression"),
    "sleep-improves-mental-health": ("mind", "Wellbeing"),
}
ALSO = {
    "ego-depletion": "act", "marshmallow-test": "act", "growth-mindset": "think",
    "learning-styles": "think", "brain-training": "think", "choice-overload": "think",
    "backfire-effect": "think", "stanford-prison-experiment": "people",
    "bystander-intervention": "people", "power-posing": "people",
    "stereotype-threat": "people", "candidate-genes-depression": "mind",
    "facial-feedback": "mind", "exercise-cognition": "think",
}
REQ = ["id", "a", "s", "t", "c", "f", "g", "gw", "e", "n", "m", "u", "src", "q"]
DASHES = ("—", "–")
errors = []


def err(msg):
    errors.append(msg)


def no_dash(name, value, where):
    if isinstance(value, str):
        if any(d in value for d in DASHES):
            err(f"{name}: dash character in {where}")
    elif isinstance(value, list):
        for i, v in enumerate(value):
            no_dash(name, v, f"{where}[{i}]")
    elif isinstance(value, dict):
        for k, v in value.items():
            no_dash(name, v, f"{where}.{k}")


def link_of(s):
    ref = s[4].strip()
    if ref.startswith("http"):
        return ref
    return "https://doi.org/" + ref


def finding(e):
    name = e.get("id", "?")
    for k in REQ:
        if k not in e or e[k] in ("", [], None):
            err(f"{name}: missing {k}")
    if not re.fullmatch(r"[a-z0-9-]+", name):
        err(f"{name}: bad id")
    if name in MOVE:
        e["a"], e["s"] = MOVE[name]
    if name in ALSO and "x" not in e:
        e["x"] = ALSO[name]
    if e.get("a") not in AREA_IDS:
        err(f"{name}: bad area {e.get('a')}")
    if e.get("x") and e["x"] not in AREA_IDS:
        err(f"{name}: bad extra area {e.get('x')}")
    if e.get("g") not in ("A", "B", "C", "D"):
        err(f"{name}: bad grade")
    no_dash(name, e, "entry")
    sources = []
    for s in e.get("src", []):
        if len(s) != 5 or not s[2] or not s[3] or not s[4] or not isinstance(s[1], int):
            err(f"{name}: malformed source {s[:2]}")
            continue
        sources.append({"authors": s[0], "year": s[1], "title": s[2], "journal": s[3], "link": link_of(s)})
    questions = []
    for q in e.get("q", []):
        if len(q) != 2:
            err(f"{name}: malformed question")
            continue
        questions.append({"q": q[0], "a": q[1]})
    out = {
        "id": name, "area": e["a"], "sub": e["s"], "also": [e["x"]] if e.get("x") else [],
        "title": e["t"], "claim": e["c"], "found": e["f"], "grade": e["g"], "gradeWhy": e["gw"],
        "effect": e["e"], "notShow": e["n"], "misreads": e["m"], "use": e["u"],
        "pro": e.get("p"), "debate": e.get("d"), "verdict": e.get("v"),
        "sources": sources, "questions": questions,
    }
    if "es" in e:
        es = e["es"]
        if es.get("k") not in ("d", "g", "r") or not isinstance(es.get("v"), (int, float)):
            err(f"{name}: bad es")
        out["es"] = {"kind": es["k"], "value": float(es["v"])}
    if "fp" in e:
        fp = e["fp"]
        rows = []
        for r in fp.get("rows", []):
            ok = len(r) == 4 and isinstance(r[0], str) and isinstance(r[1], (int, float))
            ok = ok and all(v is None or isinstance(v, (int, float)) for v in r[2:])
            if not ok:
                err(f"{name}: bad forest row {r}")
                continue
            if fp.get("k") != "SMD" and (r[1] <= 0 or any(v is not None and v <= 0 for v in r[2:])):
                err(f"{name}: non-positive ratio in forest row {r}")
            if r[2] is not None and not (r[2] <= r[1] <= r[3]):
                err(f"{name}: estimate outside interval in {r}")
            rows.append({"label": r[0], "est": float(r[1]), "lo": None if r[2] is None else float(r[2]), "hi": None if r[3] is None else float(r[3])})
        if not rows:
            err(f"{name}: empty forest")
        out["forest"] = {"kind": fp.get("k", "RR"), "note": fp.get("n", ""), "rows": rows}
    if "pr" in e:
        pr = e["pr"]
        if not (isinstance(pr.get("o"), list) and 2 <= len(pr["o"]) <= 5 and isinstance(pr.get("k"), int) and 0 <= pr["k"] < len(pr["o"])):
            err(f"{name}: bad prediction")
        else:
            out["predict"] = {"q": pr["q"], "options": pr["o"], "answer": pr["k"], "ordered": bool(pr.get("ord")), "explain": pr.get("x", "")}
    return out


findings, seen = [], set()
for path in sorted(glob.glob(os.path.join(ROOT, "data", "b*.json"))) + sorted(glob.glob(os.path.join(ROOT, "data", "c*.json"))):
    for e in json.load(open(path, encoding="utf-8")):
        if e.get("id") in seen:
            err(f"{e.get('id')}: duplicate id")
        seen.add(e.get("id"))
        findings.append(finding(e))
ids = {f["id"] for f in findings}


def load(name):
    """Reads content/<name> and, if present, every .json list in content/<name without .json>/ in file-name order."""
    p = os.path.join(ROOT, "content", name)
    out = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else []
    d = p[:-5]
    if os.path.isdir(d):
        for f in sorted(os.listdir(d)):
            if f.endswith(".json"):
                out += json.load(open(os.path.join(d, f), encoding="utf-8"))
    return out


def need(owner, fid):
    if fid not in ids:
        err(f"{owner}: refers to missing finding {fid}")


concepts = []
for c in load("concepts.json"):
    no_dash(c["id"], c, "concept")
    for fid in c.get("f", []):
        need(c["id"], fid)
    concepts.append({"id": c["id"], "term": c["t"], "short": c["s"], "body": c["b"], "example": c.get("x"), "findings": c.get("f", [])})
concept_ids = {c["id"] for c in concepts}

paths = []
lesson_ids = set()
for p in load("paths.json"):
    no_dash(p["id"], p, "path")
    if p.get("area") not in AREA_IDS:
        err(f"{p['id']}: bad area")
    lessons = []
    for ls in p["lessons"]:
        if ls["id"] in lesson_ids:
            err(f"{ls['id']}: duplicate lesson id")
        lesson_ids.add(ls["id"])
        blocks, refs = [], []
        for b in ls["body"]:
            kind = b[0]
            if kind in ("p", "h", "key", "q"):
                blocks.append({"t": kind, "x": b[1]})
            elif kind == "f":
                need(ls["id"], b[1])
                refs.append(b[1])
                blocks.append({"t": "f", "id": b[1]})
            elif kind == "c":
                if b[1] not in concept_ids:
                    err(f"{ls['id']}: refers to missing concept {b[1]}")
                blocks.append({"t": "c", "id": b[1]})
            elif kind == "stat":
                blocks.append({"t": "stat", "v": b[1], "x": b[2]})
            elif kind == "list":
                blocks.append({"t": "list", "items": b[1]})
            else:
                err(f"{ls['id']}: unknown block {kind}")
        for fid in ls.get("f", []):
            need(ls["id"], fid)
            if fid not in refs:
                refs.append(fid)
        chk = ls.get("check")
        check = None
        if chk:
            if not (isinstance(chk.get("k"), int) and 0 <= chk["k"] < len(chk["o"])):
                err(f"{ls['id']}: bad check")
            check = {"q": chk["q"], "options": chk["o"], "answer": chk["k"], "explain": chk.get("x", "")}
        # Reading time counts the prose plus the embedded finding and concept cards (about 45 and 25 words each).
        words = sum(len(b.get("x", "").split()) + sum(len(i.split()) for i in b.get("items", [])) for b in blocks)
        words += sum(45 if b["t"] == "f" else 25 if b["t"] == "c" else 0 for b in blocks)
        lessons.append({"id": ls["id"], "title": ls["t"], "minutes": max(2, -(-words // 200)), "blocks": blocks, "findings": refs, "check": check})
    paths.append({"id": p["id"], "title": p["t"], "subtitle": p["s"], "area": p["area"], "lessons": lessons})

principles = []
for i, pr in enumerate(load("principles.json")):
    no_dash(pr.get("id", str(i)), pr, "principle")
    need(pr["id"], pr["f"])
    principles.append({"id": pr["id"], "text": pr["t"], "finding": pr["f"]})

practices = []
for pc in load("practices.json"):
    no_dash(pc["id"], pc, "practice")
    for fid in pc.get("f", []):
        need(pc["id"], fid)
    if pc.get("a") not in AREA_IDS:
        err(f"{pc['id']}: bad area")
    practices.append({"id": pc["id"], "title": pc["t"], "why": pc["w"], "how": pc["h"], "findings": pc.get("f", []), "caution": pc.get("c"), "area": pc["a"]})

if errors:
    print("\n".join(errors))
    sys.exit(1)

subs = {}
for f in findings:
    subs.setdefault(f["area"], [])
    if f["sub"] not in subs[f["area"]]:
        subs[f["area"]].append(f["sub"])
areas = [{"id": a[0], "name": a[1], "blurb": a[2], "subs": sorted(subs.get(a[0], []))} for a in AREAS]
content = {
    "version": 2, "checked": CHECKED, "areas": areas, "findings": findings,
    "paths": paths, "principles": principles, "practices": practices, "concepts": concepts,
}
assets = os.path.join(ROOT, "app", "src", "main", "assets")
os.makedirs(assets, exist_ok=True)
json.dump(content, open(os.path.join(assets, "content.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
by_id = {f["id"]: f for f in findings}
widget = [{"text": p["text"], "title": by_id[p["finding"]]["title"], "area": by_id[p["finding"]]["area"]} for p in principles]
json.dump(widget, open(os.path.join(assets, "principles.json"), "w", encoding="utf-8"), ensure_ascii=False)

by_area, by_grade = {}, {}
for f in findings:
    by_area[f["area"]] = by_area.get(f["area"], 0) + 1
    by_grade[f["grade"]] = by_grade.get(f["grade"], 0) + 1
print(f"{len(findings)} findings, {sum(len(f['sources']) for f in findings)} sources, "
      f"{sum(len(f['questions']) for f in findings)} questions, {sum(1 for f in findings if 'predict' in f)} predictions")
print(f"{len(paths)} paths, {sum(len(p['lessons']) for p in paths)} lessons, {len(principles)} principles, "
      f"{len(practices)} practices, {len(concepts)} concepts")
print("areas", by_area, "grades", by_grade)
