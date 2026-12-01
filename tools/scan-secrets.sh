#!/usr/bin/env bash
# Minimal secret/binary scan of tracked files. Exit 1 on findings. Not a substitute for a full scanner.
set -u
cd "$(dirname "$0")/.."
bad=0
if git ls-files | grep -iE '\.(jks|keystore|p12|pfx|pem|key|apk|aab|so|zip|tar|gz|img|zim|gguf)$|\.pass$'; then echo "FOUND: forbidden file types tracked"; bad=1; fi
if git ls-files -z | xargs -0 grep -InE 'BEGIN [A-Z ]*PRIVATE KEY|AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{30,}|gho_[A-Za-z0-9]{30,}|AIza[0-9A-Za-z_-]{35}|xox[abp]-[0-9A-Za-z-]{10,}'; then echo "FOUND: secret-like strings"; bad=1; fi
[ "$bad" = 0 ] && echo "scan-secrets: clean"
exit $bad
