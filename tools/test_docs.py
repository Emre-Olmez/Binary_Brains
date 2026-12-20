"""Regression checks for the shared Markdown files, using a disposable Git repo."""

from contextlib import redirect_stdout
from io import StringIO
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
from tempfile import TemporaryDirectory
from types import SimpleNamespace
import unittest
from unittest.mock import patch

import docs


class DocumentTests(unittest.TestCase):
    def setUp(self):
        temp = TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        for name in (*docs.DOCS, "AGENTS.md", "README.md", "compose.yaml", ".gitattributes"):
            shutil.copyfile(docs.ROOT / name, self.root / name)
        shutil.copytree(docs.ROOT / "docs/adr", self.root / "docs/adr")
        override = patch.object(docs, "ROOT", self.root)
        override.start()
        self.addCleanup(override.stop)
        # The fixture has no change records, so no step may start as checked.
        roadmap = self.root / "roadmap.md"
        roadmap.write_text(re.sub(r"^(\| P[0-9]+-[^|\s]+ \| )\[x\]", r"\1[ ]",
                                  docs.read(roadmap), flags=re.MULTILINE), encoding="utf-8")
        self.run_tool("sync")

    def mark(self, key, value):
        path = self.root / "roadmap.md"
        text, count = re.subn(rf"^\| {re.escape(key)} \| [^|]*? \|", f"| {key} | {value} |",
                              docs.read(path), flags=re.MULTILINE)
        self.assertEqual(1, count)
        path.write_text(text, encoding="utf-8")

    def row(self, key):
        return re.search(rf"^\| {re.escape(key)} \| ([^|]*?) \|",
                         docs.read(self.root / "roadmap.md"), re.MULTILINE).group(1)

    def run_tool(self, command, **options):
        with redirect_stdout(StringIO()) as output:
            docs.run(SimpleNamespace(command=command, **{"base": None, **options}))
        return output.getvalue().strip()

    def git(self, *args):
        return subprocess.check_output(
            ["git", "-c", "user.name=Docs Test", "-c", "user.email=test@example.org",
             "-c", "commit.gpgsign=false", "-c", "core.autocrlf=false",
             "-c", "core.hooksPath=" + os.devnull, *args],
            cwd=self.root, encoding="utf-8", stderr=subprocess.STDOUT,
        ).strip()

    def baseline(self):
        self.git("init", "-b", "develop")
        self.commit("baseline")
        return self.git("rev-parse", "HEAD")

    def commit(self, subject):
        self.git("add", ".")
        self.git("commit", "-m", subject)

    def record(self, task, note="example", state="sürüyor"):
        path = self.root / self.run_tool("new", task=task)
        template = docs.read(path)
        content = template.replace("TODO", state, 1).replace("TODO", note)
        path.write_text(content, encoding="utf-8")
        self.run_tool("sync")
        return path

    def gate(self, phase, expected_code):
        with redirect_stdout(StringIO()) as output:
            code = docs.run(SimpleNamespace(command="gate", phase=phase))
        self.assertEqual(expected_code, code)
        return json.loads(output.getvalue())

    def test_status_tracks_latest_records_and_all_steps(self):
        self.record("P0-X")
        self.record("P0-X", state="engelli")
        phases = json.loads(self.run_tool("status"))["phases"]
        self.assertIsNone(phases["P0"]["previous_phase"])
        self.assertEqual("P0", phases["P1"]["previous_phase"])
        tasks = phases["P0"]["tasks"]
        self.assertEqual("planlandı", tasks["P0-A"]["state"])
        self.assertIsNone(tasks["P0-A"]["record"])
        self.assertEqual("engelli", tasks["P0-X"]["state"])
        self.assertEqual("docs/changes/P0-X/002.md", tasks["P0-X"]["record"])
        self.assertIn("P0-X.01", tasks["P0-X"]["steps"])
        self.assertIn("P0-X.05", tasks["P0-X"]["steps"])
        self.assertEqual([], tasks["P0-X"]["done_steps"])
        self.assertEqual("P0-X.01", tasks["P0-X"]["next_step"])
        self.assertEqual(phases["P0"], self.gate("P0", 1))

    def test_gate_requires_all_lanes_and_previous_phases(self):
        for lane in "ABC":
            self.record("P0-" + lane, state="tamamlandı")
        pending = self.gate("P0", 1)
        self.assertEqual(["P0-X"], pending["open_tasks"])
        self.assertEqual([], pending["x_blockers"])
        self.record("P0-X", state="tamamlandı")
        for lane in "ABCX":
            self.record("P1-" + lane, state="tamamlandı")
        self.assertTrue(self.gate("P1", 0)["complete"])
        self.record("P0-C", state="engelli")
        self.run_tool("check")
        self.assertEqual(["P0-C"], self.gate("P0", 1)["x_blockers"])
        blocked = self.gate("P1", 1)
        self.assertEqual([], blocked["open_tasks"])
        self.assertEqual(["P0-C"], blocked["x_blockers"])
        self.assertFalse(blocked["complete"])

    def test_task_marks_follow_latest_record(self):
        self.assertEqual("[ ]", self.row("P0-A"))
        self.record("P0-A", state="tamamlandı")
        self.assertEqual("[x]", self.row("P0-A"))
        self.run_tool("check")
        self.record("P0-A", state="engelli")
        self.assertEqual("[ ]", self.row("P0-A"))
        self.mark("P0-B", "[x]")
        with self.assertRaisesRegex(docs.DocError, "roadmap.md"):
            self.run_tool("check")
        self.run_tool("sync")
        self.assertEqual("[ ]", self.row("P0-B"))

    def test_step_marks_report_next_open_step(self):
        self.record("P0-B")
        self.mark("P0-B.01", "[x]")
        self.mark("P0-B.03", "[x]")
        self.run_tool("check")
        task = json.loads(self.run_tool("status"))["phases"]["P0"]["tasks"]["P0-B"]
        self.assertEqual(["P0-B.01", "P0-B.03"], task["done_steps"])
        self.assertEqual("P0-B.02", task["next_step"])
        for step in task["steps"]:
            self.mark(step, "[x]")
        task = json.loads(self.run_tool("status"))["phases"]["P0"]["tasks"]["P0-B"]
        self.assertIsNone(task["next_step"])
        self.assertEqual("sürüyor", task["state"])

    def test_checked_step_requires_task_record(self):
        self.mark("P0-C.01", "[x]")
        with self.assertRaisesRegex(docs.DocError, "P0-C.01: işaretli adım"):
            self.run_tool("check")
        self.record("P0-C")
        self.run_tool("check")

    def test_invalid_marks_are_rejected(self):
        path = self.root / "roadmap.md"
        text = docs.read(path)
        for key, bad in (("P0-A.01", "[X]"), ("P0-A.01", "x"), ("P0-A", "[v]")):
            with self.subTest(key=key, bad=bad):
                self.mark(key, bad)
                with self.assertRaisesRegex(docs.DocError, "Bitti"):
                    self.run_tool("sync")
                path.write_text(text, encoding="utf-8")
        missing = text.replace("| P0-A.01 | [ ] | ", "| P0-A.01 | ")
        path.write_text(missing, encoding="utf-8")
        with self.assertRaisesRegex(docs.DocError, "Bitti"):
            self.run_tool("sync")
        self.assertEqual(missing, docs.read(path))

    def test_gate_rejects_unknown_phase(self):
        with self.assertRaisesRegex(docs.DocError, "Bilinmeyen faz"):
            self.run_tool("gate", phase="P99")

    def test_malformed_steps_are_rejected(self):
        path = self.root / "roadmap.md"
        text = docs.read(path)
        for bad in ("P0-A.01", "P0-A.04", "P0-B.01", "P9-A.02", "P0-A.2"):
            with self.subTest(bad=bad):
                path.write_text(text.replace("| P0-A.02 |", f"| {bad} |"), encoding="utf-8")
                with self.assertRaisesRegex(docs.DocError, "adım"):
                    self.run_tool("check")

    def test_acceptance_matrix_matches_prd_and_references_real_steps(self):
        prd = docs.read(self.root / "prd.md")
        roadmap = docs.read(self.root / "roadmap.md")
        steps = docs.task_steps(roadmap, docs.tasks(roadmap))
        known = {step for values in steps.values() for step in values}
        expected = re.findall(r"^\| (AC-\d+) \|", prd, re.MULTILINE)
        requirements = set(re.findall(r"^\| (FR-\d+) \|", prd, re.MULTILINE))
        referenced = set()
        rows = re.findall(r"^\| (AC-\d+) \| ([^|]+) \| ([^|]+) \|", roadmap, re.MULTILINE)
        self.assertTrue(expected)
        self.assertEqual(expected, [row[0] for row in rows])
        for case, sources, checks in rows:
            referenced.update(sources.split(", "))
            for step in checks.split(", "):
                self.assertIn(step, known, case)
        self.assertEqual(requirements, referenced)

    def test_three_branches_merge_with_all_summaries(self):
        # Simulate a Windows checkout before the first LF-only write on each branch.
        for name in docs.DOCS:
            path = self.root / name
            path.write_text(docs.read(path), encoding="utf-8", newline="\r\n")
        start = self.baseline()
        tasks = ("P0-A", "P0-B", "P0-C")
        for task in tasks:
            self.git("switch", "-c", task, "develop")
            self.record(task, "change-" + task)
            self.commit(task)
            self.run_tool("check", base="develop")
        self.git("switch", "develop")
        for task in tasks:
            self.git("merge", "--no-ff", "-m", "merge " + task, task)
        self.run_tool("check", base=start)
        self.assertEqual("", self.git("status", "--porcelain"))
        for name in docs.DOCS:
            for task in tasks:
                self.assertEqual(1, docs.read(self.root / name).count("change-" + task))

    def test_second_record_supersedes_summary_and_sync_is_stable(self):
        first = self.record("P0-B", "old-summary")
        second = self.record("P0-B", "new-summary")
        self.assertTrue(first.is_file())
        self.assertEqual("002.md", second.name)
        before = {name: (self.root / name).read_bytes() for name in docs.DOCS}
        self.run_tool("sync")
        for name, content in before.items():
            self.assertEqual(content, (self.root / name).read_bytes())
            self.assertIn(b"new-summary", content)
            self.assertNotIn(b"old-summary", content)

    def test_missing_record_fails_delta_check(self):
        start = self.baseline()
        (self.root / "sample.txt").write_text("sample", encoding="utf-8")
        self.git("add", "sample.txt")
        with self.assertRaisesRegex(docs.DocError, "Yeni görev"):
            self.run_tool("check", base=start)

    def test_record_without_staged_summaries_is_rejected(self):
        start = self.baseline()
        self.record("P0-A")
        self.git("add", "docs/changes")
        with self.assertRaisesRegex(docs.DocError, "sahneleyin"):
            self.run_tool("check", base=start)
        self.git("add", *docs.DOCS)
        self.run_tool("check", base=start)

    def test_nested_blocks_cannot_overwrite_other_areas(self):
        path = self.root / "Agent.md"
        text = docs.read(path).replace("<!-- /sync:A -->", "")
        broken = text.replace("<!-- /sync:B -->", "<!-- /sync:B --><!-- /sync:A -->")
        path.write_text(broken, encoding="utf-8")
        with self.assertRaisesRegex(docs.DocError, "işaretçi"):
            self.run_tool("sync")
        self.assertEqual(broken, docs.read(path))

    def test_previous_record_cannot_be_changed(self):
        old = self.record("P0-C", "original")
        start = self.baseline()
        old.write_text(docs.read(old).replace("original", "edited"), encoding="utf-8")
        self.record("P0-C", "next")
        self.git("add", ".")
        with self.assertRaisesRegex(docs.DocError, "Geçmiş"):
            self.run_tool("check", base=start)

    def test_stale_summary_is_detected_and_repaired(self):
        self.record("P0-A", "stale-test")
        path = self.root / "prd.md"
        path.write_text(docs.read(path).replace("stale-test", "edited"), encoding="utf-8")
        with self.assertRaisesRegex(docs.DocError, "prd.md"):
            self.run_tool("check")
        self.run_tool("sync")
        self.run_tool("check")

    def test_unknown_task_and_template_are_rejected(self):
        with self.assertRaisesRegex(docs.DocError, "Bilinmeyen"):
            self.run_tool("new", task="P99-Z")
        self.run_tool("new", task="P0-X")
        with self.assertRaisesRegex(docs.DocError, "Durum"):
            self.run_tool("sync")

    def test_skipped_number_is_rejected(self):
        first = self.record("P0-X")
        shutil.copyfile(first, first.with_name("003.md"))
        with self.assertRaisesRegex(docs.DocError, "sıra"):
            self.run_tool("check")

    def test_missing_local_link_is_rejected(self):
        with self.assertRaisesRegex(docs.DocError, "bağlantı"):
            docs.check_links({"test": "[missing](missing.md)"})


if __name__ == "__main__":
    unittest.main()
