"""Refresh per-workstream summaries without modifying hand-written requirements."""

import argparse
import html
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
    latest = load_records(ids)
    rendered = {name: render(texts[name], field, ids, latest)
                for name, field in DOCS.items()}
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
    commands.add_parser("check").add_argument("--base", help="PR hedefi veya commit")
    try:
        run(parser.parse_args())
    except (DocError, OSError, UnicodeError, subprocess.CalledProcessError) as err:
        print(f"Belge denetimi başarısız: {err}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
