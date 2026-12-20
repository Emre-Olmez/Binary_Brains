"""Single-watch recording: start, pause, resume, finish. Times come from the caller.

The simulator has no clock or sensor. Each transition carries a whole-second UTC
time that may not go back. Pauses are excluded from the active duration. Finish
validates the summary against watch v1 and queues it in the durable outbox in the
same transaction, so a recording is never half closed.
"""

from datetime import datetime, timedelta
import json
import re

import contract
import outbox


TIME = re.compile(r"[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z", re.ASCII)
METERS = re.compile(r"[0-9]{1,10}", re.ASCII)
FORMAT = "%Y-%m-%dT%H:%M:%SZ"


def parse_time(value):
    if not TIME.fullmatch(value):
        raise ValueError("expected whole-second UTC time")
    return datetime.strptime(value, FORMAT)


def summary(row, ended_at, distance_meters, duration_seconds):
    session, sport, event_id, ngo_id, started_at = row
    return {
        "schemaVersion": 1, "sessionId": session, "revision": 1, "source": "demo",
        "sport": sport, "startedAt": started_at, "endedAt": ended_at,
        "distanceMeters": distance_meters, "durationSeconds": duration_seconds,
        "eventId": event_id, "ngoId": ngo_id,
    }


def ensure_table(db):
    db.execute("""
        CREATE TABLE IF NOT EXISTS recording(
            session TEXT PRIMARY KEY,
            sport TEXT NOT NULL,
            event_id TEXT NOT NULL,
            ngo_id TEXT NOT NULL,
            started_at TEXT NOT NULL,
            last_at TEXT NOT NULL,
            active_seconds INTEGER NOT NULL DEFAULT 0,
            state TEXT NOT NULL CHECK (state IN ('running', 'paused', 'finished'))
        )
    """)


def open_recording(db, at):
    ensure_table(db)
    row = db.execute("""
        SELECT session, state, last_at, active_seconds FROM recording
        WHERE state IN ('running', 'paused')
    """).fetchone()
    if row is None:
        raise ValueError("no session is recording")
    session, state, last_at, active = row
    elapsed = (parse_time(at) - parse_time(last_at)).total_seconds()
    if elapsed < 0:
        raise ValueError("time went back")
    return session, state, active + (int(elapsed) if state == "running" else 0)


def start(db, session, sport, event_id, ngo_id, at, distance_sensor="available"):
    # Without a distance sensor v1 has no honest distanceMeters, so nothing is recorded.
    if distance_sensor != "available":
        raise ValueError("distance sensor not available")
    ensure_table(db)
    # Validate every start field against v1 now instead of failing at finish.
    probe = summary((session, sport, event_id, ngo_id, at),
                    (parse_time(at) + timedelta(seconds=1)).strftime(FORMAT), 0, 1)
    contract.parse("activity", json.dumps(probe))
    if db.execute("SELECT 1 FROM recording WHERE state IN ('running', 'paused')").fetchone():
        raise ValueError("another session is recording")
    known = db.execute("SELECT 1 FROM recording WHERE session=?", (session,)).fetchone()
    if known or db.execute("SELECT 1 FROM outbox WHERE session=?", (session,)).fetchone():
        raise ValueError("session id already used")
    db.execute("""
        INSERT INTO recording (session, sport, event_id, ngo_id, started_at, last_at, state)
        VALUES (?, ?, ?, ?, ?, ?, 'running')
    """, (session, sport, event_id, ngo_id, at, at))


def pause(db, at):
    session, state, active = open_recording(db, at)
    if state != "running":
        raise ValueError("session is not running")
    db.execute("UPDATE recording SET state='paused', last_at=?, active_seconds=? WHERE session=?",
               (at, active, session))


def resume(db, at):
    session, state, active = open_recording(db, at)
    if state != "paused":
        raise ValueError("session is not paused")
    db.execute("UPDATE recording SET state='running', last_at=? WHERE session=?", (at, session))


def finish(db, distance_meters, at):
    if not METERS.fullmatch(distance_meters):
        raise ValueError("expected whole meters")
    session, _, active = open_recording(db, at)
    row = db.execute("""
        SELECT session, sport, event_id, ngo_id, started_at FROM recording WHERE session=?
    """, (session,)).fetchone()
    message = contract.parse("activity", json.dumps(
        summary(row, at, int(distance_meters), active)))
    db.execute("UPDATE recording SET state='finished', last_at=?, active_seconds=? WHERE session=?",
               (at, active, session))
    outbox.enqueue(db, message)
