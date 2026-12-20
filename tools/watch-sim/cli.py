"""P0 watch simulator. Only synthetic activity and ACK messages go to stdout."""

import argparse
import json
import sqlite3
import sys
import unittest

import contract
import outbox


def read_input(kind, path):
    if path is None:
        return contract.load_example(kind)
    if path == "-":
        raw = sys.stdin.buffer.read(4097)
    else:
        with open(path, "rb") as stream:
            raw = stream.read(4097)
    if len(raw) > 4096:
        raise ValueError("input too large")
    return contract.parse(kind, raw)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", default="/state/outbox.sqlite")
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("enqueue").add_argument("path", nargs="?")
    commands.add_parser("ack").add_argument("path")
    for name in ("send", "status", "test"):
        commands.add_parser(name)
    args = parser.parse_args()
    if args.command == "test":
        tests = unittest.defaultTestLoader.discover("tests/watch")
        return 0 if unittest.TextTestRunner().run(tests).wasSuccessful() else 1
    try:
        if args.command == "enqueue":
            outbox.transact(args.db, outbox.enqueue, read_input("activity", args.path))
        elif args.command == "ack":
            outbox.transact(args.db, outbox.acknowledge, read_input("ack", args.path))
        elif args.command == "send":
            body = outbox.transact(args.db, outbox.send)
            if body is not None:
                print(body)
        elif args.command == "status":
            print(json.dumps(outbox.transact(args.db, outbox.status)))
    except (OSError, ValueError, RecursionError, sqlite3.Error):
        print("Simulator input or storage error", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
