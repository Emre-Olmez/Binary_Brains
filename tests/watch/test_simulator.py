import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

import contract


class SimulatorTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.db = str(Path(temp.name) / "outbox.sqlite")
        self.activity = contract.load_example("activity")
        self.ack = contract.load_example("ack")

    def invoke(self, command, message=None, expected=0):
        # Every exchange uses a new process to exercise persistence across crashes.
        args = [sys.executable, "tools/watch-sim/cli.py", "--db", self.db, command]
        if message is not None:
            args.append("-")
        result = subprocess.run(args, input=json.dumps(message), text=True,
                                capture_output=True, timeout=15)
        self.assertEqual(result.returncode, expected, result.stderr)
        if expected:
            self.assertEqual("Simulator input or storage error\n", result.stderr)
        return json.loads(result.stdout) if result.stdout else None

    def test_lost_ack_resends_after_restart_and_duplicate_ack_is_safe(self):
        self.invoke("enqueue")
        self.assertEqual(self.invoke("status"), dict(pending=1, delivered=0, attempts=0))
        first = self.invoke("send")
        self.assertEqual(first, self.activity)
        self.invoke("enqueue")
        self.assertEqual(self.invoke("send"), first)
        self.invoke("ack", self.ack)
        self.invoke("ack", self.ack)
        self.invoke("enqueue")
        self.assertIsNone(self.invoke("send"))
        self.assertEqual(self.invoke("status"), dict(pending=0, delivered=1, attempts=2))

    def test_old_or_foreign_ack_cannot_clear_current_revision(self):
        self.invoke("enqueue")
        self.invoke("send")
        current = dict(self.activity, revision=2, distanceMeters=3001)
        self.invoke("enqueue", current)
        self.invoke("ack", dict(self.ack, revision=2))  # Never sent.
        self.assertEqual(current, self.invoke("send"))
        self.invoke("ack", self.ack)
        self.invoke("ack", dict(self.ack, revision=2, sessionId="different"))
        self.assertEqual(current, self.invoke("send"))
        self.invoke("ack", dict(self.ack, revision=2))
        self.assertIsNone(self.invoke("send"))

    def test_conflict_stale_revision_and_non_demo_source_do_not_replace_record(self):
        current = dict(self.activity, revision=2)
        self.invoke("enqueue", current)
        for bad in (self.activity, dict(current, sport="walking"),
                    dict(current, revision=3, source="watch")):
            self.invoke("enqueue", bad, expected=1)
        self.invoke("ack", dict(self.ack, raw="synthetic"), expected=1)
        self.assertEqual(self.invoke("send"), current)

    def test_two_sessions_survive_a_disconnection_and_late_delivery(self):
        second = dict(self.activity, sessionId="session-038",
                      startedAt="2026-12-01T09:21:00Z", endedAt="2026-12-01T09:41:00Z")
        self.invoke("enqueue", second)
        self.invoke("enqueue", self.activity)
        self.assertEqual(self.invoke("status")["pending"], 2)
        self.assertEqual(second, self.invoke("send"))
        self.assertEqual(self.activity, self.invoke("send"))
        self.invoke("ack", self.ack)
        self.assertEqual(self.invoke("send"), second)
        self.assertEqual(self.invoke("status"), dict(pending=1, delivered=1, attempts=3))
