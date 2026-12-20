"""Durable single-demo-account outbox. No network or health store access."""

import json
import sqlite3


def enqueue(db, message):
    if message["source"] != "demo":
        raise ValueError("simulator accepts demo input only")
    session = message["sessionId"]
    revision = message["revision"]
    body = json.dumps(message, sort_keys=True, separators=(",", ":"))
    current = db.execute("SELECT revision, body FROM outbox WHERE session = ?", (session,)).fetchone()
    if current:
        if current == (revision, body):
            return
        if current[0] >= revision:
            raise ValueError("stale revision or conflict")
    db.execute("""
        INSERT INTO outbox (session, revision, body) VALUES (?, ?, ?)
        ON CONFLICT(session) DO UPDATE SET revision=excluded.revision,
            body=excluded.body, attempts=0, delivered=0
    """, (session, revision, body))


def send(db):
    # Only the exact ACK can clear this pending revision. A lost response is retried.
    row = db.execute("""
        SELECT session, body FROM outbox WHERE delivered=0 ORDER BY attempts, rowid LIMIT 1
    """).fetchone()
    if not row:
        return None
    db.execute("UPDATE outbox SET attempts=attempts+1 WHERE session=?", (row[0],))
    return row[1]


def acknowledge(db, ack):
    db.execute("""
        UPDATE outbox SET delivered=1
        WHERE session=? AND revision=? AND attempts>0
    """, (ack["sessionId"], ack["revision"]))


def status(db):
    pending, delivered, attempts = db.execute("""
        SELECT COUNT(*) FILTER (WHERE delivered=0),
               COUNT(*) FILTER (WHERE delivered=1),
               COALESCE(SUM(attempts), 0) FROM outbox
    """).fetchone()
    return {"pending": pending, "delivered": delivered, "attempts": attempts}


def transact(path, operation, *args):
    db = sqlite3.connect(path)
    try:
        with db:
            db.execute("BEGIN IMMEDIATE")
            db.execute("""
                CREATE TABLE IF NOT EXISTS outbox(
                    session TEXT PRIMARY KEY,
                    revision INTEGER NOT NULL,
                    body TEXT NOT NULL,
                    attempts INTEGER NOT NULL DEFAULT 0,
                    delivered INTEGER NOT NULL DEFAULT 0
                )
            """)
            return operation(db, *args)
    finally:
        db.close()
