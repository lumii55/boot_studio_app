#!/system/bin/sh

MODDIR="${0%/*}"
LOGFILE="$MODDIR/bas_module.log"
PREVIOUS_LOGFILE="$MODDIR/bas_module.previous.log"
CACHE_FILE="$MODDIR/saved_paths.txt"
SCHEMA_FILE="$MODDIR/.paths_schema"
ENV_FILE="$MODDIR/.paths_environment"
COMPAT_FLAG="$MODDIR/.compat_bind"
LEGACY_COMPANION_PKG="com.bootcreator.companion"

. "$MODDIR/path_utils.sh" || exit 0

COMPAT_BOUND=0
COMPAT_RESTARTED=0
if [ -f "$COMPAT_FLAG" ] && saved_paths_are_valid "$CACHE_FILE"; then
    while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
        [ -n "$TARGET_PATH" ] || continue
        is_valid_bootanimation_path "$TARGET_PATH" || continue
        CUSTOM_FILE="$(overlay_path_for_target "$MODDIR" "$TARGET_PATH")"
        if [ ! -f "$CUSTOM_FILE" ] && [ -f "$MODDIR$TARGET_PATH" ]; then
            CUSTOM_FILE="$MODDIR$TARGET_PATH"
        fi
        if [ -f "$CUSTOM_FILE" ] && [ -f "$TARGET_PATH" ]; then
            BACKUP_PATH="$MODDIR/backup$TARGET_PATH"
            if [ ! -f "$BACKUP_PATH" ] && ! cmp -s "$CUSTOM_FILE" "$TARGET_PATH" 2>/dev/null; then
                mkdir -p "$(dirname "$BACKUP_PATH")"
                if cp "$TARGET_PATH" "$BACKUP_PATH"; then
                    chmod 600 "$BACKUP_PATH" 2>/dev/null || true
                fi
            fi
            if mount -o bind "$CUSTOM_FILE" "$TARGET_PATH" 2>/dev/null; then
                chcon u:object_r:system_file:s0 "$TARGET_PATH" 2>/dev/null || true
                COMPAT_BOUND=$((COMPAT_BOUND + 1))
            fi
        fi
    done < "$CACHE_FILE"
    if [ "$COMPAT_BOUND" -gt 0 ] && [ "$(getprop sys.boot_completed 2>/dev/null)" != "1" ]; then
        setprop ctl.restart bootanim 2>/dev/null || true
        COMPAT_RESTARTED=1
    fi
fi

until [ "$(getprop sys.boot_completed)" = "1" ]; do
    sleep 1
done

sleep 2

if [ -f "$LOGFILE" ]; then
    mv -f "$LOGFILE" "$PREVIOUS_LOGFILE"
fi
: > "$LOGFILE"

log_msg() {
    echo "$(date '+%Y-%m-%d %H:%M:%S') - $1" >> "$LOGFILE"
}

log_msg "--- Boot Animation Studio Module v2 Started ---"
if [ "$COMPAT_BOUND" -gt 0 ]; then
    log_msg "Compatibility mode applied to $COMPAT_BOUND target(s) (restarted=$COMPAT_RESTARTED)."
fi

if pm path "$LEGACY_COMPANION_PKG" >/dev/null 2>&1; then
    log_msg "Removing legacy companion APK ($LEGACY_COMPANION_PKG)..."
    pm uninstall "$LEGACY_COMPANION_PKG" >/dev/null 2>&1 || true
fi

if [ -f "$MODDIR/.preview_mounts" ] && [ -x "$MODDIR/preview.sh" ]; then
    /system/bin/sh "$MODDIR/preview.sh" stop >/dev/null 2>&1 || true
fi

NEEDS_RESCAN=0
if ! saved_paths_are_valid "$CACHE_FILE"; then
    NEEDS_RESCAN=1
elif [ "$(cat "$SCHEMA_FILE" 2>/dev/null)" != "$PATH_SCHEMA_VERSION" ]; then
    NEEDS_RESCAN=1
fi

if [ "$NEEDS_RESCAN" -eq 1 ]; then
    log_msg "Path cache missing or outdated. Running bootanimation path scan..."
    if /system/bin/sh "$MODDIR/rescan_paths.sh"; then
        log_msg "Path scan completed successfully."
    else
        log_msg "Warning: Path scan failed."
        exit 0
    fi
else
    PATH_ENV_STATUS="$(path_environment_status "$ENV_FILE")"
    case "$PATH_ENV_STATUS" in
        changed)
            log_msg "Android build changed since last scan; manual rescan recommended in BAS app."
            ;;
        unknown)
            write_path_environment_marker "$ENV_FILE" || true
            ;;
    esac
fi

while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
    [ -n "$TARGET_PATH" ] || continue
    is_valid_bootanimation_path "$TARGET_PATH" || continue
    OVERLAY_FILE="$(overlay_path_for_target "$MODDIR" "$TARGET_PATH")"
    if [ -f "$TARGET_PATH" ] && [ ! -f "$OVERLAY_FILE" ] && [ ! -f "$MODDIR$TARGET_PATH" ]; then
        BACKUP_PATH="$MODDIR/backup$TARGET_PATH"
        if [ ! -f "$BACKUP_PATH" ]; then
            mkdir -p "$(dirname "$BACKUP_PATH")"
            if cp "$TARGET_PATH" "$BACKUP_PATH"; then
                chmod 600 "$BACKUP_PATH" 2>/dev/null
                log_msg "Stock backup created for: $TARGET_PATH"
            fi
        fi
    fi
done < "$CACHE_FILE"

if [ -x "$MODDIR/rotate_boot.sh" ]; then
    /system/bin/sh "$MODDIR/rotate_boot.sh" >> "$LOGFILE" 2>&1 || true
fi

log_msg "Post-boot tasks finished."
exit 0
