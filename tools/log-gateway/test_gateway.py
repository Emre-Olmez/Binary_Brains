"""Exercise the HTTP boundary on loopback, with no Docker or VictoriaLogs dependency."""

from http.client import HTTPConnection
import json
from threading import Thread
import unittest
from unittest.mock import patch

import gateway


EVENT = {
    "service": "simulator",
    "level": "info",
    "event": "ack",
    "outcome": "retry",
    "trace_id": "0123456789abcdef0123456789abcdef",
}


class GatewayTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server = gateway.Server(("127.0.0.1", 0), gateway.Handler)
        cls.addClassCleanup(cls.server.server_close)
        thread = Thread(target=cls.server.serve_forever, daemon=True)
        thread.start()
        cls.addClassCleanup(thread.join)
        cls.addClassCleanup(cls.server.shutdown)

    def setUp(self):
        upstream = patch("gateway.HTTPConnection")
        self.logs = upstream.start().return_value
        self.addCleanup(upstream.stop)
        self.logs.getresponse.return_value.status = 200

    def request(self, body=None, path="/events", media="application/json", headers=None):
        client = HTTPConnection(*self.server.server_address, timeout=3)
        try:
            client.request("GET" if body is None else "POST", path, body,
                           {"Content-Type": media, **(headers or {})})
            response = client.getresponse()
            self.assertEqual(response.read(), b"")
            return response.status
        finally:
            client.close()

    def test_forwards_only_the_event_and_fixed_metadata(self):
        self.assertEqual(self.request(json.dumps(EVENT)), 204)
        self.logs.request.assert_called_once()
        method, path, body, headers = self.logs.request.call_args.args
        self.assertEqual((method, path), ("POST", "/insert/jsonline?_stream_fields=service,level"))
        self.assertEqual(headers["Content-Type"], "application/stream+json")
        self.assertEqual(len(body.splitlines()), 1)
        self.assertEqual(json.loads(body), {**EVENT, "environment": "local", "_msg": "ack"})

    def test_invalid_values_and_extra_fields_never_reach_storage(self):
        for update in ({"user": "synthetic"}, {"_msg": "untrusted"}, {"event": "free text"},
                       {"service": "other"}, {"outcome": "unknown"}, {"level": ["info"]},
                       {"trace_id": "0" * 32}, {"trace_id": "f" * 32 + "\n"},
                       {"trace_id": "A" * 32}, {"trace_id": "xyz"}):
            with self.subTest(update=update):
                self.assertEqual(self.request(json.dumps({**EVENT, **update})), 400)
        self.logs.request.assert_not_called()

    def test_rejects_missing_duplicate_or_malformed_input(self):
        duplicate = '{"event":"extra",' + json.dumps(EVENT)[1:]
        for data in (duplicate, "{}", "[]", "null", "{", b"\xff", json.dumps(EVENT) * 2):
            with self.subTest(data=data):
                self.assertEqual(self.request(data), 400)
        self.logs.request.assert_not_called()

    def test_refuses_unsafe_framing_and_non_event_routes(self):
        body = json.dumps(EVENT)
        self.assertEqual(self.request(" " * 1025), 413)
        self.assertEqual(self.request(body, media="text/plain"), 415)
        self.assertEqual(self.request(body, headers={"Transfer-Encoding": "chunked"}), 400)
        self.assertEqual(self.request(body, path="/events?token=synthetic"), 404)
        self.assertEqual(self.request(path="/insert/jsonline"), 404)
        self.logs.request.assert_not_called()

    def test_health_checks_storage_and_does_not_follow_redirects(self):
        self.assertEqual(self.request(path="/health"), 200)
        self.assertEqual(self.logs.request.call_args.args[:2], ("GET", "/health"))
        self.logs.getresponse.return_value.status = 302
        self.assertEqual(self.request(path="/health"), 503)

    def test_failed_ingestion_does_not_claim_success_or_retry(self):
        self.logs.getresponse.return_value.status = 500
        self.assertEqual(self.request(json.dumps(EVENT)), 503)
        self.logs.request.side_effect = TimeoutError()
        self.assertEqual(self.request(json.dumps(EVENT)), 503)
        self.assertEqual(self.logs.request.call_count, 2)
        self.assertEqual(self.logs.close.call_count, 2)
