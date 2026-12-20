"""P1-C session flow on the simulator: start, pause, resume, finish and delivery.

Every command runs in a new process against the same SQLite file, so each test
also proves that the recording and the finished summary survive a restart.
Times are given by the caller as whole-second UTC values; the simulator has no
clock or sensor of its own. Interface under test:

    start <sessionId> --sport S --event E --ngo N --at T
    pause --at T | resume --at T | finish --distance-meters M --at T

Only one session records at a time. Successful commands print nothing; a
finished session is queued in the outbox and leaves through send/ack. Any
rejected input or transition exits 1 with the simulator's single error line.
"""

import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

import contract


T0 = "2026-12-01T09:00:00Z"


def at(clock):
    return f"2026-12-01T{clock}Z"


class SessionFlowTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.db = str(Path(temp.name) / "outbox.sqlite")
        self.activity = contract.load_example("activity")
        self.ack = contract.load_example("ack")

    def run_cli(self, *args, message=None):
        argv = [sys.executable, "tools/watch-sim/cli.py", "--db", self.db, *args]
        if message is not None:
            argv.append("-")
        return subprocess.run(argv, input=json.dumps(message) if message is not None else "",
                              text=True, capture_output=True, timeout=15)

    def ok(self, *args, message=None):
        result = self.run_cli(*args, message=message)
        self.assertEqual(result.returncode, 0, result.stderr)
        return json.loads(result.stdout) if result.stdout else None

    def fails(self, *args):
        # Every rejection, format or state, takes the simulator's single error path.
        result = self.run_cli(*args)
        self.assertEqual(result.returncode, 1, f"{args}: {result.stderr}")
        self.assertEqual("Simulator input or storage error\n", result.stderr)
        self.assertEqual("", result.stdout)

    def start(self, session="session-037", clock="09:00:00", sport="running"):
        self.ok("start", session, "--sport", sport, "--event", "event-a",
                "--ngo", "ngo-a", "--at", at(clock))

    def finish(self, clock, meters=3000):
        self.ok("finish", "--distance-meters", str(meters), "--at", at(clock))

    def assert_outbox(self, pending, delivered, attempts):
        self.assertEqual(self.ok("status"),
                         dict(pending=pending, delivered=delivered, attempts=attempts))

    # P1-C.01 · start, pause, resume, finish

    def test_uninterrupted_run_produces_the_shared_example(self):
        self.start()
        self.finish("09:20:00")
        self.assert_outbox(1, 0, 0)
        self.assertEqual(self.activity, self.ok("send"))

    def test_each_supported_sport_keeps_its_value(self):
        for number, sport in enumerate(("walking", "cycling"), start=1):
            with self.subTest(sport=sport):
                session = f"session-{sport}"
                start = f"{9 + number:02d}:00:00"
                self.start(session=session, clock=start, sport=sport)
                self.finish(f"{9 + number:02d}:20:00")
                self.assertEqual(dict(self.activity, sessionId=session, sport=sport,
                                      startedAt=at(start),
                                      endedAt=at(f"{9 + number:02d}:20:00")),
                                 self.ok("send"))

    def test_pause_is_excluded_from_active_duration(self):
        self.start()
        self.ok("pause", "--at", at("09:05:00"))
        self.ok("resume", "--at", at("09:06:00"))
        self.finish("09:21:00")
        expected = dict(self.activity, endedAt=at("09:21:00"))
        self.assertEqual(expected, self.ok("send"))
        self.assertEqual(expected, contract.parse("activity", json.dumps(expected)))

    def test_multiple_pauses_and_finish_while_paused(self):
        self.start()
        self.ok("pause", "--at", at("09:05:00"))   # 300 s active
        self.ok("resume", "--at", at("09:05:30"))
        self.ok("pause", "--at", at("09:10:00"))   # +270 s
        self.ok("resume", "--at", at("09:12:00"))
        self.ok("pause", "--at", at("09:22:30"))   # +630 s = 1200 s
        self.finish("09:30:00")
        self.assertEqual(dict(self.activity, endedAt=at("09:30:00")), self.ok("send"))

    def test_nothing_is_queued_before_finish(self):
        self.start()
        self.ok("pause", "--at", at("09:05:00"))
        self.ok("resume", "--at", at("09:06:00"))
        self.assertIsNone(self.ok("send"))
        self.assert_outbox(0, 0, 0)

    def test_invalid_transitions_leave_the_session_unchanged(self):
        self.fails("pause", "--at", T0)                      # nothing started
        self.fails("finish", "--distance-meters", "3000", "--at", T0)
        self.start()
        self.fails("resume", "--at", at("09:01:00"))         # not paused
        self.fails("start", "session-038", "--sport", "running", "--event", "event-a",
                   "--ngo", "ngo-a", "--at", at("09:01:00"))  # one recording at a time
        self.ok("pause", "--at", at("09:05:00"))
        self.fails("pause", "--at", at("09:06:00"))          # already paused
        self.fails("resume", "--at", at("09:04:59"))         # clock went back
        self.ok("resume", "--at", at("09:06:00"))
        self.fails("finish", "--distance-meters", "3000", "--at", at("09:05:59"))
        self.finish("09:21:00")
        self.assertEqual(dict(self.activity, endedAt=at("09:21:00")), self.ok("send"))
        self.assert_outbox(1, 0, 1)

    def test_rejected_start_input_records_nothing(self):
        for args in (("--sport", "swimming", "--at", T0),
                     ("--sport", "running", "--at", "2026-12-01T09:00:00+03:00"),
                     ("--sport", "running", "--at", "2026-12-01T09:00:00.5Z"),
                     ("--sport", "running", "--at", "2026-12-35T09:00:00Z")):
            with self.subTest(args=args):
                self.fails("start", "session-037", "--event", "event-a",
                           "--ngo", "ngo-a", *args)
        self.fails("start", "bad id", "--sport", "running", "--event", "event-a",
                   "--ngo", "ngo-a", "--at", T0)
        self.fails("pause", "--at", at("09:01:00"))          # still nothing recording
        self.start()
        self.finish("09:20:00")
        self.assertEqual(self.activity, self.ok("send"))

    def test_rejected_finish_keeps_recording(self):
        self.start()
        self.fails("finish", "--distance-meters", "3000", "--at", T0)   # 0 s active
        self.fails("finish", "--distance-meters", "-1", "--at", at("09:20:00"))
        self.fails("finish", "--distance-meters", "0.5", "--at", at("09:20:00"))
        self.assert_outbox(0, 0, 0)
        self.finish("09:20:00")
        self.assertEqual(self.activity, self.ok("send"))

    def test_finished_session_is_closed(self):
        self.start()
        self.finish("09:20:00")
        self.fails("pause", "--at", at("09:21:00"))
        self.fails("resume", "--at", at("09:21:00"))
        self.fails("finish", "--distance-meters", "3500", "--at", at("09:25:00"))
        self.fails("start", "session-037", "--sport", "running", "--event", "event-a",
                   "--ngo", "ngo-a", "--at", at("09:30:00"))  # session id is not reused
        self.assert_outbox(1, 0, 0)
        self.assertEqual(self.activity, self.ok("send"))

    # P1-C.02 · resend after the phone comes back

    def test_summary_survives_disconnection_and_is_resent_until_matching_ack(self):
        self.start()
        self.ok("pause", "--at", at("09:05:00"))
        self.ok("resume", "--at", at("09:06:00"))
        self.finish("09:21:00")
        self.assert_outbox(1, 0, 0)                          # phone unreachable, kept
        first = self.ok("send")                              # response lost
        second = self.ok("send")                             # phone back, retry
        self.assertEqual(first, second)
        self.assertEqual((1, "session-037"), (second["revision"], second["sessionId"]))
        self.ok("ack", message=dict(self.ack, revision=2))   # unknown revision
        self.assertEqual(first, self.ok("send"))
        self.ok("ack", message=self.ack)
        self.ok("ack", message=self.ack)                     # duplicate ACK is harmless
        self.assertIsNone(self.ok("send"))
        self.assert_outbox(0, 1, 3)

    def test_two_close_runs_are_delivered_independently(self):
        self.start()
        self.finish("09:20:00")
        self.assertEqual(self.activity, self.ok("send"))     # ACK lost
        self.start(session="session-038", clock="09:21:00")
        self.finish("09:41:00", meters=2900)
        second = dict(self.activity, sessionId="session-038", startedAt=at("09:21:00"),
                      endedAt=at("09:41:00"), distanceMeters=2900)
        self.assertEqual(second, self.ok("send"))
        self.ok("ack", message=self.ack)
        self.assertEqual(second, self.ok("send"))
        self.ok("ack", message=dict(self.ack, sessionId="session-038"))
        self.assertIsNone(self.ok("send"))
        self.assert_outbox(0, 2, 3)


if __name__ == "__main__":
    unittest.main()
