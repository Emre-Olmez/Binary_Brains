"""Watch v1 wire format. Keep the clock and unit checks independent of transport."""

from datetime import datetime
import json
from pathlib import Path

from jsonschema import Draft202012Validator
from jsonschema.exceptions import ValidationError


ROOT = Path(__file__).resolve().parents[2] / "contracts" / "watch"


def validator(kind):
    schema = json.loads((ROOT / f"{kind}-v1.schema.json").read_text(encoding="utf-8"))
    Draft202012Validator.check_schema(schema)
    return Draft202012Validator(schema)


VALIDATORS = {name: validator(name) for name in ("activity", "ack")}


def unique_fields(pairs):
    values = dict(pairs)
    if len(values) != len(pairs):
        raise ValueError("duplicate field")
    return values


def reject_number(_):
    # JSON Schema accepts 1.0 as integer. v1 requires integer tokens on the wire.
    raise ValueError("expected an integer")


def parse(kind, raw):
    if isinstance(raw, bytes):
        raw = raw.decode("utf-8")
    message = json.loads(raw, object_pairs_hook=unique_fields,
                         parse_constant=reject_number, parse_float=reject_number)
    try:
        VALIDATORS[kind].validate(message)
    except ValidationError:
        raise ValueError("invalid message") from None
    if kind == "activity":
        start, end = (datetime.strptime(message[key], "%Y-%m-%dT%H:%M:%SZ")
                      for key in ("startedAt", "endedAt"))
        if (end - start).total_seconds() < message["durationSeconds"]:
            raise ValueError("activity time window too short")
    return message


def load_example(kind):
    return parse(kind, (ROOT / "examples" / f"{kind}-v1.json").read_bytes())
