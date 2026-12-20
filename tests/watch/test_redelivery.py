"""P2-C.02 screen off, late delivery, back-to-back runs and re-transmission.

Every command is a new process on the same SQLite file. Working assumption:
the screen turning off is not a pause, so recording time keeps counting; only
an explicit pause is excluded. A summary's identity and movement fields are
fixed at finish and never follow the delivery time.
"""

import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

import contract


P2 = contract.ROOT / "examples" / "p2"
FIXED = ("sessionId", "revision", "startedAt", "endedAt", "durationSeconds")


class RedeliveryTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.db = str(Path(temp.name) / "outbox.sqlite")
        self.shared = contract.load_example("activity")
        self.ack = contract.load_example("ack")

    def ok(self, *args, message=None):
        argv = [sys.executable, "tools/watch-sim/cli.py", "--db", self.db, *args]
        if message is not None:
            argv.append("-")
        result = subprocess.run(argv, input=json.dumps(message) if message else "",
                                text=True, capture_output=True, timeout=15)
        self.assertEqual(result.returncode, 0, result.stderr)
        return json.loads(result.stdout) if result.stdout else None

    def record(self, sample, pauses=()):
        self.ok("start", sample["sessionId"], "--sport", sample["sport"], "--event",
                sample["eventId"], "--ngo", sample["ngoId"], "--at", sample["startedAt"])
        for pause_at, resume_at in pauses:
            self.ok("pause", "--at", pause_at)
            self.ok("resume", "--at", resume_at)
        self.ok("finish", "--distance-meters", str(sample["distanceMeters"]),
                "--at", sample["endedAt"])

    def acknowledge(self, sample):
        self.ok("ack", message=dict(self.ack, sessionId=sample["sessionId"],
                                    revision=sample["revision"]))

    def test_screen_off_is_not_a_pause(self):
        self.ok("start", "session-037", "--sport", "running", "--event", "event-a",
                "--ngo", "ngo-a", "--at", "2026-12-01T09:00:00Z")
        # Screen off for 15 minutes: no command, the process is gone.
        self.ok("pause", "--at", "2026-12-01T09:15:00Z")
        self.ok("resume", "--at", "2026-12-01T09:16:00Z")
        self.ok("finish", "--distance-meters", "3000", "--at", "2026-12-01T09:21:00Z")
        self.assertEqual(dict(self.shared, endedAt="2026-12-01T09:21:00Z"), self.ok("send"))

    def test_late_delivery_keeps_movement_time_and_duration(self):
        self.record(self.shared)
        # Phone unreachable for days; the user records more runs meanwhile.
        for name in ("walking-5000m", "running-5000m", "cycling-5000m"):
            self.record(contract.parse("activity", (P2 / f"{name}.json").read_bytes()))
        self.assertEqual(4, self.ok("status")["pending"])
        delivered = self.ok("send")
        self.assertEqual(self.shared, delivered)
        self.assertEqual("2026-12-01T09:20:00Z", delivered["endedAt"])

    def test_back_to_back_runs_keep_separate_identities(self):
        second = contract.parse("activity", (P2 / "running-after-037.json").read_bytes())
        self.record(self.shared)
        self.record(second)                       # starts the same second the first ended
        first_sent, second_sent = self.ok("send"), self.ok("send")
        self.assertEqual((self.shared, second), (first_sent, second_sent))
        self.acknowledge(second)
        self.assertEqual(self.shared, self.ok("send"))   # first run is not lost
        self.acknowledge(self.shared)
        self.assertIsNone(self.ok("send"))
        self.assertEqual(dict(pending=0, delivered=2, attempts=3), self.ok("status"))

    def test_retransmission_keeps_identity_time_and_active_duration(self):
        paused = dict(self.shared, endedAt="2026-12-01T09:21:00Z")
        self.record(paused, pauses=(("2026-12-01T09:05:00Z", "2026-12-01T09:06:00Z"),))
        other = contract.parse("activity", (P2 / "running-after-037.json").read_bytes())
        sent = [self.ok("send")]
        self.record(dict(other, startedAt="2026-12-01T09:21:00Z", endedAt="2026-12-01T09:41:00Z"))
        for _ in range(3):                        # interleaved with another pending run
            sent.append(self.ok("send"))
        own = [message for message in sent if message["sessionId"] == "session-037"]
        self.assertGreaterEqual(len(own), 2)
        for message in own:
            self.assertEqual({key: paused[key] for key in FIXED},
                             {key: message[key] for key in FIXED})
        self.assertEqual(1200, own[-1]["durationSeconds"])


if __name__ == "__main__":
    unittest.main()
