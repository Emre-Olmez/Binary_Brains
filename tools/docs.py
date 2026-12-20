"""Refresh per-workstream summaries without modifying hand-written requirements."""

import argparse
import html
import json
from pathlib import Path
import re
import subprocess
import sys


ROOT = Path(__file__).resolve().parents[1]
RECORDS = Path("docs/changes")
DOCS = {"prd.md": "PRD", "roadmap.md": "Plan", "Agent.md": "Agent"}
LANES = "ABCX"
STATES = ("planlandı", "sürüyor", "engelli", "tamamlandı")
FIELDS = ("Durum", *DOCS.values(), "Kanıt")
TASK = r"P[0-9]+-[ABCX]"
RECORD = re.compile(rf"docs/changes/({TASK})/([0-9]{{3}})\.md")
# Task and step rows carry a "Bitti" cell right after their ID.
MARKED_ROW = re.compile(r"^\| (P[0-9]+-[^|\s]+) \| ([^|]*?) \|", re.MULTILINE)
TASK_ROW = re.compile(rf"^\| ({TASK}) \| [^|]*? \|", re.MULTILINE)
DONE, OPEN = "[x]", "[ ]"


class DocError(ValueError):
    """Invalid change record, plan, or generated section."""


def require(ok, message):
    if not ok:
        raise DocError(message)


def read(path):
    require(not path.is_symlink() and path.resolve().is_relative_to(ROOT),
            f"Depo dışına yönlendirme yasak: {path}")
    return path.read_text(encoding="utf-8")


def tasks(roadmap):
    ids = re.findall(rf"^\| ({TASK}) \|", roadmap, re.MULTILINE)
    require(ids and len(set(ids)) == len(ids), "Eksik veya yinelenen görev kimliği")
    for phase in {task.split("-")[0] for task in ids}:
        require(all(f"{phase}-{lane}" in ids for lane in LANES),
                f"{phase} için A, B, C ve X satırları gerekli")
    return ids


def task_steps(roadmap, ids):
    """A task's ordered steps can span several tables, e.g. P0-X preparation."""
    steps = {task: [] for task in ids}
    for step in re.findall(r"^\| (P[0-9]+-[^|\s]*\.[^|\s]*) \|", roadmap, re.MULTILINE):
        task = step.partition(".")[0]
        require(task in steps, f"Bilinmeyen adım sahibi: {step}")
        expected = f"{task}.{len(steps[task]) + 1:02d}"
        require(step == expected, f"{step}: beklenen adım {expected}")
        steps[task].append(step)
    for task in ids:
        require(steps[task], f"{task}: adım bulunamadı")
    return steps


def is_done(task, latest):
    return task in latest and latest[task][2]["Durum"] == "tamamlandı"


def step_marks(roadmap, steps, latest):
    """Read the hand-set step markers. A checked step needs a task record."""
    marks = dict(MARKED_ROW.findall(roadmap))
    expected = {key for task, items in steps.items() for key in (task, *items)}
    require(set(marks) == expected, "Bitti sütunu yalnız görev ve adım satırlarında olmalı")
    for key, mark in marks.items():
        require(mark in (DONE, OPEN), f"{key}: Bitti sütunu `{OPEN}` veya `{DONE}` olmalı")
    for task, items in steps.items():
        for step in items:
            require(marks[step] == OPEN or task in latest,
                    f"{step}: işaretli adım için {task} görev kaydı gerekli")
    return {step: marks[step] == DONE for items in steps.values() for step in items}


def mark_tasks(roadmap, latest):
    """Task markers are derived from the latest record, so sync owns them."""
    def mark(match):
        task = match.group(1)
        return f"| {task} | {DONE if is_done(task, latest) else OPEN} |"
    return TASK_ROW.sub(mark, roadmap)


def phase_status(steps, latest, marks):
    """Gate against current records, including regressions in earlier phases."""
    phases = {}
    previous = None
    earlier_open = []
    for phase in dict.fromkeys(task.split("-")[0] for task in steps):
        entries = {}
        for lane in LANES:
            task = f"{phase}-{lane}"
            _, path, row = latest.get(task, (0, None, {"Durum": "planlandı"}))
            done = [step for step in steps[task] if marks[step]]
            entries[task] = {
                "state": row["Durum"], "record": path, "steps": steps[task],
                "done_steps": done,
                "next_step": next((s for s in steps[task] if not marks[s]), None),
            }
        pending = [task for task in entries if entries[task]["state"] != "tamamlandı"]
        phases[phase] = {
            "previous_phase": previous,
            "tasks": entries,
            "open_tasks": pending,
            "x_blockers": earlier_open + [task for task in pending if not task.endswith("-X")],
            "complete": not earlier_open and not pending,
        }
        previous = phase
        earlier_open.extend(pending)
    return phases


def new_record(task):
    require(task in tasks(read(ROOT / "roadmap.md")), f"Bilinmeyen görev: {task}")
    folder = ROOT / RECORDS / task
    require(folder.resolve().is_relative_to(ROOT) and not folder.is_symlink(),
            "Geçersiz kayıt yolu")
    folder.mkdir(exist_ok=True, parents=True)
    numbers = [int(p.stem) for p in folder.glob("*.md") if p.stem.isdigit()]
    number = max(numbers, default=0) + 1
    require(number <= 999, "Görev kayıt sınırı aşıldı")
    path = folder / f"{number:03d}.md"
    with path.open("x", encoding="utf-8", newline="\n") as dest:
        dest.write(f"# {task}\n\n")
        for field in FIELDS:
            dest.write(f"- {field}: TODO\n")
    print(path.relative_to(ROOT).as_posix())


def parse_record(path, task):
    lines = read(path).strip().splitlines()
    require(lines[:2] == [f"# {task}", ""] and len(lines) == len(FIELDS) + 2,
            f"{path}: başlık ve beş alan gerekli")
    result = {}
    for key, line in zip(FIELDS, lines[2:]):
        prefix = f"- {key}: "
        value = line.removeprefix(prefix).strip()
        require(line.startswith(prefix) and value and "TODO" not in value.upper()
                and "<!--" not in value and len(value) <= 360,
                f"{path}: {key} alanını tamamlayın (en çok 360 karakter)")
        result[key] = value
    require(result["Durum"] in STATES, f"{path}: geçerli durumlar {STATES}")
    return result


def load_records(ids):
    latest = {}
    for path in sorted((ROOT / RECORDS).rglob("*.md")):
        relative = path.relative_to(ROOT).as_posix()
        match = RECORD.fullmatch(relative)
        require(match, f"Hatalı kayıt yolu: {relative}")
        task, sequence = match.groups()
        require(task in ids, f"{task} roadmap içinde bulunamadı")
        previous = latest[task][0] if task in latest else 0
        require(int(sequence) == previous + 1, f"{relative}: sıra atlanamaz")
        latest[task] = (int(sequence), relative, parse_record(path, task))
    return latest


def render(text, field, ids, latest):
    for lane in LANES:
        start, end = f"<!-- sync:{lane} -->", f"<!-- /sync:{lane} -->"
        require(text.count(start) == text.count(end) == 1
                and text.index(start) < text.index(end), f"{field}: {lane} işaretçisi bozuk")
        before, rest = text.split(start)
        block, after = rest.split(end)
        require("<!--" not in block, f"{field}: iç içe işaretçi {lane}")
        lines = []
        for task in ids:
            if task[-1] == lane and task in latest:
                _, path, row = latest[task]
                summary = html.escape(row[field], quote=False)
                lines.append(f"- [{task}]({path}) · **{row['Durum']}** — {summary}")
        body = "\n".join(lines) or "Henüz kayıt yok."
        text = f"{before}{start}\n{body}\n{end}{after}"
    return text


def check_links(texts):
    for name, text in texts.items():
        for link in re.findall(r"\]\(([^)\s]+)\)", text):
            if link.startswith(("https://", "http://", "#")):
                continue
            path = ROOT / link.split("#")[0]
            require(path.resolve().is_relative_to(ROOT) and path.is_file(),
                    f"{name}: geçersiz yerel bağlantı {link}")


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT, encoding="utf-8")


def check_delta(base):
    target = git("rev-parse", "--verify", "--end-of-options", base + "^{commit}").strip()
    ancestor = git("merge-base", target, "HEAD").strip()

    unstaged = git("diff", "--name-only", "-z", "--", *DOCS, RECORDS.as_posix())
    require(not unstaged, "Belgeleri ve görev kayıtlarını önce git add ile sahneleyin.")

    def paths(filters):
        raw = git("diff", "--cached", "--name-only", "-z", "--no-renames",
                  "--diff-filter=" + filters, ancestor, "--")
        return set(raw.split("\0")) - {""}

    added = paths("A")
    modified = paths("MDTUXB")
    altered = [p for p in modified if p.startswith("docs/changes/")]
    require(not altered, f"Geçmiş kayıt değiştirilemez: {altered}")
    require(any(RECORD.fullmatch(path) for path in added),
            "Yeni görev kaydı gerekli. Kaydı git add ile sahneleyin.")
    missing = set(DOCS) - (added | modified)
    require(not missing, f"Güncellenmemiş belgeler: {sorted(missing)}")


def run(args):
    if args.command == "new":
        new_record(args.task)
        return
    texts = {name: read(ROOT / name) for name in DOCS}
    ids = tasks(texts["roadmap.md"])
    steps = task_steps(texts["roadmap.md"], ids)
    latest = load_records(ids)
    marks = step_marks(texts["roadmap.md"], steps, latest)
    if args.command in ("status", "gate"):
        phases = phase_status(steps, latest, marks)
        if args.command == "status":
            print(json.dumps({"phases": phases}, ensure_ascii=False))
            return 0
        require(args.phase in phases, f"Bilinmeyen faz: {args.phase}")
        print(json.dumps(phases[args.phase], ensure_ascii=False))
        return 0 if phases[args.phase]["complete"] else 1
    rendered = {name: render(texts[name], field, ids, latest)
                for name, field in DOCS.items()}
    rendered["roadmap.md"] = mark_tasks(rendered["roadmap.md"], latest)
    check_links({**rendered, "AGENTS.md": read(ROOT / "AGENTS.md")})
    changed = [name for name in DOCS if rendered[name] != texts[name]]
    if args.command == "sync":
        for name in changed:
            (ROOT / name).write_text(rendered[name], encoding="utf-8", newline="\n")
        print("Güncellendi:", ", ".join(changed) or "değişiklik yok")
        return
    require(not changed, f"tools/docs.py sync gerekli: {changed}")
    if args.base:
        check_delta(args.base)
    print(f"OK: {len(ids)} görev, {len(latest)} kayıtlı görev, {len(DOCS)} belge")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("new").add_argument("task")
    commands.add_parser("sync")
    commands.add_parser("status", help="Görev durumlarını JSON olarak göster")
    commands.add_parser("gate", help="Faz açıksa 1 döndür").add_argument("phase")
    commands.add_parser("check").add_argument("--base", help="PR hedefi veya commit")
    try:
        return run(parser.parse_args()) or 0
    except (DocError, OSError, UnicodeError, subprocess.CalledProcessError) as err:
        print(f"Belge denetimi başarısız: {err}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
