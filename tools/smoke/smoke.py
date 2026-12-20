"""Black-box check for the local stack. Never print credentials or raw log lines."""

import argparse
from http.client import HTTPConnection
import json
import os
from pathlib import Path
import secrets
import subprocess
import time
from urllib.parse import urlencode


def check_database():
    password = Path("/run/app-secret/password").read_text().strip()
    sql = """
        SELECT current_setting('server_version_num'), current_user,
               rolsuper, rolcreatedb, rolcreaterole,
               has_schema_privilege('public', 'CREATE')
          FROM pg_roles WHERE rolname = current_user;
    """
    result = subprocess.check_output(
        ["psql", "-X", "-w", "-h", "db", "-U", "bb_app", "-d", "binary_brains", "-Atc", sql],
        env={**os.environ, "PGPASSWORD": password, "PGCONNECT_TIMEOUT": "4"},
        timeout=8, text=True,
    )
    if result.strip() != "180007|bb_app|f|f|f|f":
        raise RuntimeError("Unexpected PostgreSQL version or application role privileges")
    print("OK PostgreSQL 18.7 / bb_app / no administrative or schema creation rights")


def request(host, path, status, event=None):
    client = HTTPConnection(host, 8080, timeout=5)
    try:
        body = None if event is None else json.dumps(event)
        client.request("GET" if body is None else "POST", path, body,
                       {"Content-Type": "application/json"} if body else {})
        response = client.getresponse()
        if response.status != status:
            raise RuntimeError(f"{host} expected HTTP {status}, received {response.status}")
        if status == 302 and response.getheader("Location") != "/select/vmui/":
            raise RuntimeError("UI redirect must preserve the published host port")
        return response.read()
    finally:
        client.close()


def check_logging(outage):
    event = dict(service="infra", level="info", event="smoke", outcome="ok",
                 trace_id=secrets.token_hex(16))
    if outage:
        for path, body in (("/health", None), ("/events", event)):
            if request("log-gateway", path, 503, body):
                raise RuntimeError("Expected an empty failure response")
        print("OK unavailable storage / health and ingestion returned HTTP 503")
        return
    request("log-gateway", "/events", 400, {**event, "raw": "synthetic"})
    request("log-ui", "/insert/jsonline", 404, event)
    request("log-ui", "/internal/force_flush", 404, {})
    request("log-ui", "/", 302)
    if b"<html" not in request("log-ui", "/select/vmui/", 200).lower():
        raise RuntimeError("Expected VictoriaLogs UI")
    request("log-gateway", "/events", 204, event)
    query = urlencode({"query": 'trace_id:="' + event["trace_id"] + '"', "limit": 2})
    deadline = time.monotonic() + 20
    while time.monotonic() < deadline:
        lines = request("log-ui", "/select/logsql/query?" + query, 200).splitlines()
        if lines:
            row = json.loads(lines[0])
            expected = {**event, "environment": "local", "_msg": "smoke"}
            if len(lines) != 1 or "raw" in row or not expected.items() <= row.items():
                raise RuntimeError("Invalid stored event or duplicate")
            print("OK read-only UI / rejected extra field / one event found by trace_id")
            return
        time.sleep(0.5)
    raise RuntimeError("Log did not become queryable within 20 s")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--outage", action="store_true", help="Expect only the log store to be down")
    args = parser.parse_args()
    check_database()
    check_logging(args.outage)
