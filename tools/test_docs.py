"""Regression checks for the shared Markdown files, using a disposable Git repo."""

from contextlib import redirect_stdout
from io import StringIO
import os
from pathlib import Path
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
        for name in (*docs.DOCS, "AGENTS.md", ".gitattributes"):
            shutil.copyfile(docs.ROOT / name, self.root / name)
        shutil.copytree(docs.ROOT / "docs/adr", self.root / "docs/adr")
        override = patch.object(docs, "ROOT", self.root)
        override.start()
        self.addCleanup(override.stop)
        self.run_tool("sync")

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

    def record(self, task, note="example"):
        path = self.root / self.run_tool("new", task=task)
        template = docs.read(path)
        content = template.replace("TODO", "sürüyor", 1).replace("TODO", note)
        path.write_text(content, encoding="utf-8")
        self.run_tool("sync")
        return path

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
