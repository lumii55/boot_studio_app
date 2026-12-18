#!/system/bin/sh

MODDIR="${0%/*}"
LOGFILE="$MODDIR/bas_module.log"
PREVIOUS_LOGFILE="$MODDIR/bas_module.previous.log"
CACHE_FILE="$MODDIR/saved_paths.txt"
SCHEMA_FILE="$MODDIR/.paths_schema"
ENV_FILE="$MODDIR/.paths_environment"
LEGACY_COMPANION_PKG="com.bootcreator.companion"

. "$MODDIR/path_utils.sh" || exit 0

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

log_msg "--- Boot Animation Studio Minimal Module v2 Started ---"

# Clean up legacy v1.x companion APK once if still installed
if pm path "$LEGACY_COMPANION_PKG" >/dev/null 2>&1; then
    log_msg "Removing legacy companion APK ($LEGACY_COMPANION_PKG)..."
    pm uninstall "$LEGACY_COMPANION_PKG" >/dev/null 2>&1 || true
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

# Ensure original stock bootanimation.zip backup vault exists
while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
    [ -n "$TARGET_PATH" ] || continue
    is_valid_bootanimation_path "$TARGET_PATH" || continue
    if [ -f "$TARGET_PATH" ]; then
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

# Phase 1 will hook post-boot rotation/queue script here (rotate_boot.sh)
if [ -x "$MODDIR/rotate_boot.sh" ]; then
    /system/bin/sh "$MODDIR/rotate_boot.sh" >> "$LOGFILE" 2>&1 || true
fi

log_msg "Post-boot tasks finished. Exiting with zero background daemon."
exit 0
