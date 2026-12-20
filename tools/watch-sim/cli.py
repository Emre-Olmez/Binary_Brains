"""Run the standalone watch contract suite."""

import argparse
import unittest


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("command", choices=["test"])
    parser.parse_args()
    tests = unittest.defaultTestLoader.discover("tests/watch")
    return 0 if unittest.TextTestRunner().run(tests).wasSuccessful() else 1


if __name__ == "__main__":
    raise SystemExit(main())
