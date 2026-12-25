#!/system/bin/sh

MODDIR=${0%/*}
CACHE_FILE="$MODDIR/saved_paths.txt"
NEW_ZIP="$1"

. "$MODDIR/path_utils.sh" || exit 1

if ! saved_paths_are_valid "$CACHE_FILE"; then
    echo "Error: Scan cache is missing or invalid!"
    exit 1
fi

if [ -z "$NEW_ZIP" ] || [ ! -f "$NEW_ZIP" ]; then
    echo "Error: Boot animation file not found!"
    exit 1
fi

APPLIED=0
PRIMARY_APPLIED=""
ACTIVE_TARGET_TMP=""

cleanup_target_tmp() {
    if [ -n "$ACTIVE_TARGET_TMP" ]; then
        rm -f "$ACTIVE_TARGET_TMP"
        ACTIVE_TARGET_TMP=""
    fi
}
trap cleanup_target_tmp EXIT HUP INT TERM

while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
    [ -n "$TARGET_PATH" ] || continue
    if ! is_valid_bootanimation_path "$TARGET_PATH"; then
        echo "Error: Invalid target path in scan cache."
        exit 1
    fi

    TARGET_FILE="$(overlay_path_for_target "$MODDIR" "$TARGET_PATH")"
    TARGET_DIR="$(dirname "$TARGET_FILE")"
    if ! mkdir -p "$TARGET_DIR"; then
        echo "Error: Could not create target directory."
        exit 1
    fi

    TARGET_TMP="$TARGET_FILE.tmp.$$"
    rm -f "$TARGET_TMP"
    ACTIVE_TARGET_TMP="$TARGET_TMP"

    if [ -z "$PRIMARY_APPLIED" ]; then
        if ! cp "$NEW_ZIP" "$TARGET_TMP"; then
            echo "Error: Could not stage boot animation."
            exit 1
        fi
    else
        if ! ln "$PRIMARY_APPLIED" "$TARGET_TMP" 2>/dev/null; then
            if ! cp "$PRIMARY_APPLIED" "$TARGET_TMP"; then
                echo "Error: Could not stage boot animation target."
                exit 1
            fi
        fi
    fi

    chmod 644 "$TARGET_TMP" 2>/dev/null
    chcon u:object_r:system_file:s0 "$TARGET_TMP" 2>/dev/null
    if ! mv -f "$TARGET_TMP" "$TARGET_FILE"; then
        echo "Error: Could not commit boot animation target."
        exit 1
    fi
    ACTIVE_TARGET_TMP=""

    LEGACY_FILE="$MODDIR$TARGET_PATH"
    if [ "$LEGACY_FILE" != "$TARGET_FILE" ] && [ -f "$LEGACY_FILE" ]; then
        rm -f "$LEGACY_FILE"
    fi

    if [ -z "$PRIMARY_APPLIED" ]; then
        PRIMARY_APPLIED="$TARGET_FILE"
    fi
    APPLIED=1
done < "$CACHE_FILE"

if [ "$APPLIED" -ne 1 ]; then
    echo "Error: No valid target paths were available."
    exit 1
fi

PROP_TMP="$MODDIR/system.prop.tmp.$$"
if ! printf '%s\n' "persist.sys.bootanim.play_sound=1" "ro.bootanim.set_volume=1" > "$PROP_TMP"; then
    rm -f "$PROP_TMP"
    echo "Error: Could not create system.prop."
    exit 1
fi
chmod 644 "$PROP_TMP" 2>/dev/null
if ! mv -f "$PROP_TMP" "$MODDIR/system.prop"; then
    rm -f "$PROP_TMP"
    echo "Error: Could not commit system.prop."
    exit 1
fi

if [ "${BAS_SILENT_INJECT:-0}" != "1" ]; then
    cmd notification post -S bigtext -t "✨ Boot Creator" "tag" "Injection successful! Reboot to see your new animation!" >/dev/null 2>&1 || true
fi

echo "Success! Directory paths unlocked, Magic Mount applied and sound enabled!"
exit 0
