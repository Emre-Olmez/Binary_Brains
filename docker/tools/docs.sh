#!/bin/sh
set -eu

# Docker Desktop and GitHub runners can mount the checkout under a different UID.
export GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0=safe.directory GIT_CONFIG_VALUE_0=/workspace
case "${1:-}" in
    test)
        python -m unittest discover -s tools -p test_docs.py
        exec python -m unittest discover -s tools/log-gateway -p test_gateway.py
        ;;
    check|sync|new|status|gate) exec python tools/docs.py "$@" ;;
    *) echo 'usage: docs {check [--base REF]|sync|new TASK|test|status|gate PHASE}' >&2; exit 2 ;;
esac
