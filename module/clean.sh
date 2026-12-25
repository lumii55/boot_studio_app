#!/system/bin/sh

MODDIR=${0%/*}
CACHE_FILE="$MODDIR/saved_paths.txt"

. "$MODDIR/path_utils.sh" || exit 1

if ! saved_paths_are_valid "$CACHE_FILE"; then
    echo "Error: Nothing safe to clean!"
    exit 1
fi

while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
    [ -n "$TARGET_PATH" ] || continue
    if ! is_valid_bootanimation_path "$TARGET_PATH"; then
        echo "Error: Invalid target path in scan cache."
        exit 1
    fi
    umount "$TARGET_PATH" 2>/dev/null || true
    OVERLAY_FILE="$(overlay_path_for_target "$MODDIR" "$TARGET_PATH")"
    rm -f "$OVERLAY_FILE" "$MODDIR$TARGET_PATH"
done < "$CACHE_FILE"

rm -f "$MODDIR/system.prop" "$MODDIR/automation/current_boot.tsv" "$MODDIR/automation/next_boot.tsv"

cmd notification post -t "✨ Boot Creator" "tag" "Animation removed! 🧹 Reboot to restore original!" >/dev/null 2>&1 || true

echo "Cleanup complete!"
