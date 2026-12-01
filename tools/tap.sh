#!/usr/bin/env bash
exec python -X utf8 -I "$(dirname "$0")/tap.py" "$@"
