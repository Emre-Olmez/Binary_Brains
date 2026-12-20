"""P2-C.01 watch v1 samples for three sports and the unsupported sensor case.

contracts/watch/examples/p2/ holds the summaries B uses as test input. Every
number comes from the acceptance rows: AC-03 asks for 5 km of walking, running
and cycling on different days; the existing activity-v1.json is the 3 km run of
AC-06. All samples are synthetic (`source=demo`) and must come out of the
simulator byte for byte, so sport and source travel unchanged.
"""

from datetime import datetime
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

import contract


EXAMPLES = contract.ROOT / "examples"
P2 = EXAMPLES / "p2"


def load(path):
    return contract.parse("activity", path.read_bytes())


def wire(message):
    # The outbox stores and sends exactly this encoding.
    return json.dumps(message, sort_keys=True, separators=(",", ":"))


class SampleTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.db = str(Path(temp.name) / "outbox.sqlite")

    def sim(self, *args):
        return subprocess.run([sys.executable, "tools/watch-sim/cli.py", "--db", self.db, *args],
                              text=True, capture_output=True, timeout=15)

    def ok(self, *args):
        result = self.sim(*args)
        self.assertEqual(result.returncode, 0, result.stderr)
        return result.stdout

    def fails(self, *args):
        result = self.sim(*args)
        self.assertEqual(result.returncode, 1, f"{args}: {result.stderr}")
        self.assertEqual("Simulator input or storage error\n", result.stderr)
        self.assertEqual("", result.stdout)

    def start_args(self, sample):
        return ("start", sample["sessionId"], "--sport", sample["sport"],
                "--event", sample["eventId"], "--ngo", sample["ngoId"],
                "--at", sample["startedAt"])

    def test_every_example_is_valid_watch_v1(self):
        paths = sorted(EXAMPLES.rglob("*.json"))
        self.assertGreaterEqual(len(paths), 6)
        for path in paths:
            with self.subTest(path=path.name):
                kind = "ack" if path.name.startswith("ack") else "activity"
                contract.parse(kind, path.read_bytes())

    def test_three_sports_on_different_days_with_5000_meters(self):
        samples = [load(path) for path in sorted(P2.glob("*-5000m.json"))]
        self.assertEqual({"walking", "running", "cycling"}, {s["sport"] for s in samples})
        self.assertEqual({5000}, {s["distanceMeters"] for s in samples})
        self.assertEqual({"demo"}, {s["source"] for s in samples})
        days = {datetime.strptime(s["startedAt"], "%Y-%m-%dT%H:%M:%SZ").date() for s in samples}
        self.assertEqual(3, len(days))
        for sample in samples:
            # Each run stays inside one UTC day, so the day is not ambiguous for B.
            self.assertEqual(sample["startedAt"][:10], sample["endedAt"][:10])
        self.assertEqual(3, len({s["sessionId"] for s in samples}))

    def test_back_to_back_sample_is_a_different_run_than_the_shared_example(self):
        first = contract.load_example("activity")
        second = load(P2 / "running-after-037.json")
        self.assertNotEqual(first["sessionId"], second["sessionId"])
        self.assertEqual(first["endedAt"], second["startedAt"])
        self.assertEqual((first["eventId"], first["ngoId"]), (second["eventId"], second["ngoId"]))

    def test_simulator_reproduces_each_sample_byte_for_byte(self):
        for path in sorted(P2.glob("*.json")):
            with self.subTest(path=path.name):
                sample = load(path)
                self.ok(*self.start_args(sample))
                self.ok("finish", "--distance-meters", str(sample["distanceMeters"]),
                        "--at", sample["endedAt"])
                self.assertEqual(wire(sample) + "\n", self.ok("send"))

    def test_unsupported_distance_sensor_records_and_queues_nothing(self):
        sample = load(P2 / "walking-5000m.json")
        self.fails(*self.start_args(sample), "--distance-sensor", "unavailable")
        self.fails("finish", "--distance-meters", "5000", "--at", sample["endedAt"])
        self.assertEqual({"pending": 0, "delivered": 0, "attempts": 0},
                         json.loads(self.ok("status")))
        self.assertEqual("", self.ok("send"))
        self.fails(*self.start_args(sample), "--distance-sensor", "maybe")
        # The rejected start leaves no session behind; a supported profile still works.
        self.ok(*self.start_args(sample), "--distance-sensor", "available")
        self.ok("finish", "--distance-meters", "5000", "--at", sample["endedAt"])
        self.assertEqual(wire(sample) + "\n", self.ok("send"))


if __name__ == "__main__":
    unittest.main()
