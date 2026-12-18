#!/system/bin/sh
# Remove module state cleanly on uninstall; system restores stock bootanimation automatically.
MODDIR="${0%/*}"
rm -rf "$MODDIR/staging" "$MODDIR/.preview_mounts" 2>/dev/null || true
