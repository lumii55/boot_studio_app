#!/system/bin/sh

MODDIR="${0%/*}"
if [ -x "$MODDIR/preview.sh" ]; then
    /system/bin/sh "$MODDIR/preview.sh" stop >/dev/null 2>&1 || true
fi
rm -rf "$MODDIR/staging" "$MODDIR/.preview_mounts" "$MODDIR/.preview_watchdog.pid" 2>/dev/null || true
