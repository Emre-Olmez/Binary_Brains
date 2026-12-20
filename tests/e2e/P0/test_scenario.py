import unittest

import scenario


class ScenarioTests(unittest.TestCase):
    def test_both_deliveries_have_the_same_meaning(self):
        event = dict(scenario.EXPECTED)
        scenario.check_pair(event, event)
        # Matching fixtures can both be wrong. The independent oracle must catch it.
        for change in ({"distanceMeters": 3}, {"durationSeconds": 20},
                       {"revision": True}, {"source": "device"}, {"user": "test"},
                       {"endedAt": "2026-12-01T09:21:00Z"}):
            with self.subTest(change=change):
                invalid = {**event, **change}
                with self.assertRaises(ValueError):
                    scenario.check_pair(invalid, invalid)
                with self.assertRaises(ValueError):
                    scenario.check_pair(event, invalid)

    def test_ack_is_bound_to_the_revision_and_session(self):
        ack = dict(schemaVersion=1, sessionId="session-037", revision=1, status="stored")
        scenario.check_ack(ack)
        for change in ({"revision": 2}, {"sessionId": "other"}, {"status": "sent"}):
            with self.assertRaises(ValueError):
                scenario.check_ack({**ack, **change})
