import unittest

import access


class AccessTests(unittest.TestCase):
    def test_an_infra_event_is_not_api_evidence(self):
        trace = "4" * 32
        row = dict(service="api", level="info", event="authorization", outcome="ok",
                   environment="local", trace_id=trace, _msg="authorization")
        access.check_log(row, trace, "ok")
        for bad in ({"service": "infra"}, {"event": "smoke"}, {"outcome": "rejected"},
                    {"trace_id": "5" * 32}, {"raw": "demo"}, {"_msg": "demo"}, {"level": "warn"}):
            with self.subTest(bad=bad):
                with self.assertRaises(ValueError):
                    access.check_log({**row, **bad}, trace, "ok")
