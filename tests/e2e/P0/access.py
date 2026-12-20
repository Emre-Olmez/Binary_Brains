"""Cross the actual API, authorization layer and local read-only log endpoint."""

from http.client import HTTPConnection
import json
import re
import sys
import time
from urllib.parse import urlencode


def check_log(row, trace, outcome):
    expected = dict(service="api", event="authorization", outcome=outcome,
                    trace_id=trace, environment="local", _msg="authorization",
                    level="info" if outcome == "ok" else "warn")
    internal = {"_time", "_stream", "_stream_id"}
    if not expected.items() <= row.items() or set(row) - expected.keys() - internal:
        raise ValueError("Unexpected application log fields")


def request(host, path, expected, account=None):
    client = HTTPConnection(host, 8080, timeout=6)
    try:
        client.request("GET", path, headers={"X-Demo-Account": account} if account else {})
        response = client.getresponse()
        if response.status != expected:
            raise RuntimeError(f"Expected HTTP {expected}, got {response.status}")
        return response.getheader("X-Trace-Id"), response.read()
    finally:
        client.close()


def find_event(trace, outcome):
    query = urlencode({"query": f'trace_id:="{trace}" event:="authorization"', "limit": 2})
    deadline = time.monotonic() + 20
    while time.monotonic() < deadline:
        _, body = request("log-ui", "/select/logsql/query?" + query, 200)
        rows = body.splitlines()
        if rows:
            if len(rows) != 1:
                raise RuntimeError("Duplicate authorization event")
            check_log(json.loads(rows[0]), trace, outcome)
            return
        time.sleep(0.5)
    raise TimeoutError("API authorization event did not become queryable")


def verify(outage):
    request("api", "/health/ready", 200)
    for account, code in ((None, 401), ("ngo-b", 403), ("ngo-a", 200)):
        trace, _ = request("api", "/v1/organizations/ngo-a", code, account)
        if not re.fullmatch("[0-9a-f]{32}", trace or ""):
            raise ValueError("Missing or invalid API trace identifier")
        if not outage:
            find_event(trace, "ok" if code == 200 else "rejected")
    print("OK API 401/403/200", "during log outage" if outage else "with correlated API events")


if __name__ == "__main__":
    verify("--outage" in sys.argv)
