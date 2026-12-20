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

    def test_phone_report_needs_both_android_levels(self):
        case = '<testcase name="offlineRetryAfterReopen{}">{}</testcase>'
        report = "<testsuite>{}</testsuite>".format
        scenario.check_phone_report(report(case.format("[24]", "") + case.format("", "")))
        for cases in ("", case.format("", ""), case.format("[24]", "") + case.format("", "<skipped/>"),
                      case.format("[24]", "<failure/>") + case.format("", "")):
            with self.subTest(cases=cases), self.assertRaises(ValueError):
                scenario.check_phone_report(report(cases))

    def test_phone_ack_closes_the_outbox(self):
        before = {"pending": 1, "delivered": 0, "attempts": 2}
        after = {"pending": 0, "delivered": 1, "attempts": 2}
        scenario.check_closed(before, after, "")
        for args in ((before, before, ""), (after, after, ""), (before, after, "{}")):
            with self.subTest(args=args), self.assertRaises(ValueError):
                scenario.check_closed(*args)
