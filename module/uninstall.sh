#!/system/bin/sh

MODDIR="${0%/*}"
rm -rf "$MODDIR/staging" "$MODDIR/.preview_mounts" "$MODDIR/.preview_watchdog.pid" 2>/dev/null || true
