"""Internal, development-only intake for bounded operational events."""

from http.client import HTTPConnection, HTTPException
from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import re
import secrets


MAX_BYTES = 1024
CHOICES = {
    "service": {"api", "android", "watch", "simulator", "infra"},
    "level": {"info", "warn", "error"},
    "event": {"startup", "sync", "ack", "donation", "authorization", "payment", "smoke"},
    "outcome": {"ok", "retry", "rejected", "failed"},
}


def unique_fields(pairs):
    fields = dict(pairs)
    if len(fields) != len(pairs):
        raise ValueError
    return fields


def encode_event(raw):
    event = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_fields)
    if not isinstance(event, dict) or event.keys() != CHOICES.keys() | {"trace_id"}:
        raise ValueError
    if not all(isinstance(value, str) for value in event.values()):
        raise ValueError
    if any(event[key] not in allowed for key, allowed in CHOICES.items()):
        raise ValueError
    trace = event["trace_id"]
    if not re.fullmatch("[0-9a-f]{32}", trace) or trace == "0" * 32:
        raise ValueError
    # Keep free text out of storage. VictoriaLogs assigns the ingestion timestamp.
    event.update(environment="local", _msg=event["event"])
    return (json.dumps(event) + "\n").encode("utf-8")


def storage_available(body=None):
    logs = HTTPConnection("logs", 9428, timeout=2)
    try:
        if body is None:
            logs.request("GET", "/health")
        else:
            logs.request("POST", "/insert/jsonline?_stream_fields=service,level",
                         body, {"Content-Type": "application/stream+json"})
        return 200 <= logs.getresponse().status < 300
    except (OSError, HTTPException):
        return False
    finally:
        logs.close()


class Handler(BaseHTTPRequestHandler):
    timeout = 2

    def log_message(self, *args):
        # The default implementation records client addresses and untrusted URLs.
        pass

    def reply(self, status):
        self.close_connection = True
        self.send_response_only(status)
        self.send_header("Connection", "close")
        self.end_headers()

    def send_error(self, code, message=None, explain=None):
        self.reply(code)

    def do_GET(self):
        if self.path != "/health":
            return self.reply(404)
        self.reply(200 if storage_available() else 503)

    def do_POST(self):
        if self.path != "/events":
            return self.reply(404)
        if len(self.headers.get_all("Content-Type", [])) != 1 or (
                self.headers.get_content_type() != "application/json"):
            return self.reply(415)
        lengths = self.headers.get_all("Content-Length", [])
        if "Transfer-Encoding" in self.headers or len(lengths) != 1:
            return self.reply(400)
        if not re.fullmatch("[0-9]+", lengths[0]):
            return self.reply(400)
        if len(lengths[0]) > 4 or int(lengths[0]) > MAX_BYTES:
            return self.reply(413)
        length = int(lengths[0])
        try:
            raw = self.rfile.read(length)
            if len(raw) != length:
                return self.reply(400)
            body = encode_event(raw)
        except (ValueError, RecursionError):
            return self.reply(400)
        except TimeoutError:
            return self.reply(408)
        self.reply(204 if storage_available(body) else 503)


class Server(HTTPServer):
    # A single in-flight write with a bounded backlog is enough for the local demo.
    request_queue_size = 16

    def handle_error(self, request, client_address):
        # Never dump client addresses or tracebacks for aborted requests.
        pass


if __name__ == "__main__":
    with Server(("0.0.0.0", 8080), Handler) as server:
        startup = dict(service="infra", event="startup", level="info", outcome="ok",
                       trace_id=secrets.token_hex(16))
        storage_available(encode_event(json.dumps(startup).encode()))
        server.serve_forever()
