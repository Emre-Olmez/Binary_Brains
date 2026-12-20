import json
import unittest

import contract


class ContractTests(unittest.TestCase):
    def setUp(self):
        self.activity = contract.load_example("activity")
        self.ack = contract.load_example("ack")

    def test_examples_describe_the_same_revision(self):
        for key in ("schemaVersion", "sessionId", "revision"):
            self.assertEqual(self.activity[key], self.ack[key])
        self.assertEqual("demo", self.activity["source"])
        self.assertEqual("stored", self.ack["status"])

    def test_rejects_invalid_revisions_and_extra_fields(self):
        for kind, message in (("activity", self.activity), ("ack", self.ack)):
            with self.subTest(kind=kind):
                missing = message.copy()
                del missing["revision"]
                for bad in (missing, dict(message, revision=0), dict(message, revision=True),
                            dict(message, schemaVersion=2), dict(message, raw="synthetic"),
                            dict(message, revision=1.0), dict(message, sessionId="")):
                    with self.assertRaises(ValueError):
                        contract.parse(kind, json.dumps(bad))
        with self.assertRaises(ValueError):
            contract.parse("ack", json.dumps(dict(self.ack, status="received")))

    def test_requires_meters_and_seconds(self):
        for old, new in (("distanceMeters", "distanceKm"), ("durationSeconds", "durationMinutes")):
            wrong = self.activity.copy()
            wrong[new] = wrong.pop(old)
            with self.assertRaises(ValueError):
                contract.parse("activity", json.dumps(wrong))
        for changes in (dict(distanceMeters=-1), dict(durationSeconds=0), dict(distanceMeters=0.5)):
            with self.assertRaises(ValueError):
                contract.parse("activity", json.dumps({**self.activity, **changes}))

    def test_utc_window_must_cover_active_duration(self):
        for end in ("2026-12-01T08:59:59Z", "2026-12-01T09:00:00Z",
                    "2026-12-01T09:20:00+03:00", "2026-12-01T09:19:59Z",
                    "2026-12-35T09:20:00Z", "2026-12-01T09:20:00Z\n"):
            with self.subTest(end=end), self.assertRaises(ValueError):
                contract.parse("activity", json.dumps(dict(self.activity, endedAt=end)))
        paused = dict(self.activity, durationSeconds=1199)
        self.assertEqual(paused, contract.parse("activity", json.dumps(paused)))

    def test_invalid_wire_input_is_rejected(self):
        for raw in ('{"revision":1,' + json.dumps(self.activity)[1:], b'\xff', 'NaN', '{}', '[]'):
            with self.assertRaises(ValueError):
                contract.parse("activity", raw)
