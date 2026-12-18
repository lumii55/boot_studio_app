#!/system/bin/sh

MODDIR="${0%/*}"
LOGFILE="$MODDIR/bas_module.log"

echo "==================================="
echo "   BOOT ANIMATION STUDIO (v2)      "
echo "==================================="
if [ -f "$LOGFILE" ]; then
    tail -n 40 "$LOGFILE"
else
    echo "No module logs found yet."
fi
echo "==================================="

# Try opening the Boot Animation Studio app directly
am start -n com.bootcreator.studio/.MainActivity >/dev/null 2>&1 || true
