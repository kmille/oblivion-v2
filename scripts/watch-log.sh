#!/usr/bin/env bash
# Streams the Oblivion log from a connected test phone (USB debugging on).
# Every feature logs under ONE tag (plain German, same columns), so one command shows everything:
#   Wächter | Inaktivitäts-Löschung | Geplante Löschung | Geräteadmin | Löschung | App | Test
#
#   ./scripts/watch-log.sh            live stream (survives reboots: waits for the device)
#   ./scripts/watch-log.sh dump       print what the phone's log buffer holds right now
#   ./scripts/watch-log.sh file       print the persistent debug log file (debug build only;
#                                     also contains lines written before the first unlock)
set -euo pipefail
PKG="oblivion.v2.debug"
case "${1:-live}" in
  live) while true; do adb wait-for-device; adb logcat -v time -s OBLIVION || true; sleep 1; done ;;
  dump) adb logcat -d -v time -s OBLIVION ;;
  file) adb shell run-as "$PKG" cat "/data/user_de/0/$PKG/files/oblivion-debug.log" ;;
  *) echo "usage: $0 [live|dump|file]"; exit 1 ;;
esac
