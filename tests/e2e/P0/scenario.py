"""Independent oracle for the synthetic P0 contract and Android delivery test."""

import json
from pathlib import Path
import sys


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


def load(path):
    return Path(path).read_text(encoding="utf-8")


def validate(stage):
    from jsonschema import Draft202012Validator

    if stage == "ack":
        ack = json.loads(load("/state/stored.json"))
        check_ack(ack)
        Draft202012Validator(json.loads(load("/watch/ack-v1.schema.json"))).validate(ack)
        print("OK Android ACK matches watch schema, session and revision")
        return

    spec = json.loads(load("/http/openapi.yaml"))
    require_equal(spec["openapi"], "3.1.2", "OpenAPI version")
    http = spec["components"]["schemas"]["Activity"]
    watch = json.loads(load("/watch/activity-v1.schema.json"))
    examples = [json.loads(load(f"/{side}/examples/activity-v1.json")) for side in ("watch", "http")]
    check_pair(*examples)
    if stage == "deliveries":
        events = [json.loads(load(f"/state/{name}.json")) for name in ("first", "retry")]
        check_pair(*events)
        examples.extend(events)
    for schema in (http, watch):
        Draft202012Validator.check_schema(schema)
        validator = Draft202012Validator(schema)
        for event in examples:
            validator.validate(event)
    print(f"OK {stage} / two schemas / 3000 m / 1200 s / UTC / demo")


if __name__ == "__main__":
    validate(sys.argv[1])
