"""P1-C hand-off to the phone rehearsal.

The P0 rehearsal (tests/e2e/P0/verify.ps1) seeds the simulator with `enqueue`
and compares deliveries with the shared example. These tests pin the session
flow that replaces it: start at 09:00, finish at 09:20 with 3000 m. The command
sequence and outbox states mirror that rehearsal; tests/e2e itself is not ours.
"""

import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

import contract


DROP_IN = (
    ("start", "session-037", "--sport", "running", "--event", "event-a",
     "--ngo", "ngo-a", "--at", "2026-12-01T09:00:00Z"),
    ("finish", "--distance-meters", "3000", "--at", "2026-12-01T09:20:00Z"),
)


class RehearsalHandOffTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.dir = Path(temp.name)

    def sim(self, db, *args):
        # Raw stdout: the rehearsal stores exactly these bytes in /state/*.json.
        result = subprocess.run(
            [sys.executable, "tools/watch-sim/cli.py", "--db", str(self.dir / db), *args],
            text=True, capture_output=True, timeout=15)
        self.assertEqual(result.returncode, 0, result.stderr)
        return result.stdout

    def record(self, db, *steps):
        for step in steps:
            self.assertEqual("", self.sim(db, *step))

    def test_session_flow_is_byte_identical_to_enqueue(self):
        self.sim("enqueue.sqlite", "enqueue")
        self.record("session.sqlite", *DROP_IN)
        self.assertEqual(self.sim("enqueue.sqlite", "status"), self.sim("session.sqlite", "status"))
        seeded = self.sim("enqueue.sqlite", "send")
        recorded = self.sim("session.sqlite", "send")
        self.assertEqual(seeded, recorded)
        self.assertEqual(contract.load_example("activity"), json.loads(recorded))

    def test_drop_in_passes_the_phone_rehearsal_outbox_checks(self):
        self.record("state.sqlite", *DROP_IN)
        first = self.sim("state.sqlite", "send")
        retry = self.sim("state.sqlite", "send")            # first ACK dropped
        self.assertEqual(first, retry)
        self.assertEqual(contract.load_example("activity"), json.loads(first))
        # The phone's ACK arrives as a file, like /state/stored.json in the rehearsal.
        stored = self.dir / "stored.json"
        stored.write_text(json.dumps(contract.load_example("ack")), encoding="utf-8")
        before = json.loads(self.sim("state.sqlite", "status"))
        self.assertEqual("", self.sim("state.sqlite", "ack", str(stored)))
        after = json.loads(self.sim("state.sqlite", "status"))
        extra = self.sim("state.sqlite", "send")
        self.assertEqual(dict(pending=1, delivered=0, attempts=2), before)
        self.assertEqual(dict(pending=0, delivered=1, attempts=2), after)
        self.assertEqual("", extra.strip())

    def test_a_paused_run_differs_from_the_example_only_in_end_time(self):
        start, finish = DROP_IN
        self.record("paused.sqlite", start,
                    ("pause", "--at", "2026-12-01T09:05:00Z"),
                    ("resume", "--at", "2026-12-01T09:06:00Z"),
                    finish[:-1] + ("2026-12-01T09:21:00Z",))
        delivered = json.loads(self.sim("paused.sqlite", "send"))
        example = contract.load_example("activity")
        changed = {key for key in example if delivered[key] != example[key]}
        self.assertEqual({"endedAt"}, changed)
        self.assertEqual(example["durationSeconds"], delivered["durationSeconds"])


if __name__ == "__main__":
    unittest.main()
