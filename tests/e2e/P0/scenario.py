"""Independent oracle for the synthetic P0 contract and Android delivery test."""

import json
from pathlib import Path
import sys
import xml.etree.ElementTree as ET


EXPECTED = {
    "schemaVersion": 1, "sessionId": "session-037", "revision": 1,
    "eventId": "event-a", "ngoId": "ngo-a", "sport": "running", "source": "demo",
    "startedAt": "2026-12-01T09:00:00Z", "endedAt": "2026-12-01T09:20:00Z",
    "distanceMeters": 3000, "durationSeconds": 1200,
}


def require_equal(actual, expected, name):
    # JSON distinguishes true from 1 even though Python dictionary equality doesn't.
    if json.dumps(actual, sort_keys=True) != json.dumps(expected, sort_keys=True):
        raise ValueError(f"Unexpected {name} for P0. Check source, units, UTC and revision.")


def check_pair(first, retry):
    require_equal(first, EXPECTED, "activity")
    require_equal(retry, first, "retry")


def check_ack(ack):
    expected = {key: EXPECTED[key] for key in ("schemaVersion", "sessionId", "revision")}
    require_equal(ack, {**expected, "status": "stored"}, "ACK")


def check_phone_report(report):
    # One run on each end of the supported Android range, API 24 and 37.
    cases = [case for case in ET.fromstring(report).iter("testcase")
             if case.get("name", "").startswith("offlineRetryAfterReopen")]
    if len(cases) != 2 or any(len(case) for case in cases):
        raise ValueError("Phone delivery test must pass on both Android levels")


def check_closed(before, after, extra):
    require_equal(before, {"pending": 1, "delivered": 0, "attempts": 2}, "outbox before ACK")
    require_equal(after, {"pending": 0, "delivered": 1, "attempts": 2}, "outbox after ACK")
    if extra.strip():
        raise ValueError("Simulator sent the activity again after the phone ACK")


def load(path):
    return Path(path).read_text(encoding="utf-8")


def validate(stage):
    from jsonschema import Draft202012Validator

    if stage == "closed":
        before, after = (json.loads(load(f"/state/{name}.json")) for name in ("before", "after"))
        check_closed(before, after, load("/state/extra.json"))
        print("OK phone ACK clears the simulator outbox / no further retry")
        return
    if stage == "ack":
        # The test writes this file only after receiving both injected deliveries.
        check_phone_report(load("/state/phone.xml"))
        ack = json.loads(load("/state/stored.json"))
        check_ack(ack)
        Draft202012Validator(json.loads(load("/watch/ack-v1.schema.json"))).validate(ack)
        print("OK Android tests on two API levels / ACK matches watch schema, session and revision")
        return

    spec = json.loads(load("/http/openapi.yaml"))
    require_equal(spec["openapi"], "3.1.2", "OpenAPI version")
    responses = spec["paths"]["/v1/organizations/{id}"]["get"]["responses"]
    for code in ("200", "401", "403"):
        media = "application/json" if code == "200" else "application/problem+json"
        content = responses[code]["content"][media]
        response = json.loads(load(f"/http/examples/organization-{code}.json"))
        require_equal(response, content["example"], f"HTTP {code}")
        schema = {"components": spec["components"], **content["schema"]}
        Draft202012Validator.check_schema(schema)
        Draft202012Validator(schema).validate(response)
        if code != "200":
            require_equal(response["status"], int(code), "problem status")
    print("OK OpenAPI organization examples 200, 401, 403")
    http = spec["components"]["schemas"]["Activity"]
    watch = json.loads(load("/watch/activity-v1.schema.json"))
    examples = [json.loads(load(f"/{side}/examples/activity-v1.json")) for side in ("watch", "http")]
    check_pair(*examples)
    check_ack(json.loads(load("/watch/examples/ack-v1.json")))
    if stage == "deliveries":
        events = [json.loads(load(f"/state/{name}.json")) for name in ("first", "retry")]
        check_pair(*events)
        examples.extend(events)
    for schema in (http, watch):
        Draft202012Validator.check_schema(schema)
        validator = Draft202012Validator(schema)
        for event in examples:
            validator.validate(event)
        for key in ("revision", "distanceMeters", "durationSeconds", "source"):
            if validator.is_valid({k: v for k, v in EXPECTED.items() if k != key}):
                raise ValueError(f"Contract accepted missing {key}")
        for change in ({"revision": 0}, {"durationSeconds": 0}, {"distanceMeters": -1},
                       {"source": "manual"}, {"points": 30}):
            if validator.is_valid({**EXPECTED, **change}):
                raise ValueError("Invalid source, units, revision or client-supplied points")
    print(f"OK {stage} / two schemas / 3000 m / 1200 s / UTC / demo")


if __name__ == "__main__":
    validate(sys.argv[1])
