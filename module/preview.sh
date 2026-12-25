#!/system/bin/sh

MODDIR="${0%/*}"
CACHE_FILE="$MODDIR/saved_paths.txt"
MARKER_FILE="$MODDIR/.preview_mounts"
PID_FILE="$MODDIR/.preview_watchdog.pid"
ACTION="${1:-status}"

. "$MODDIR/path_utils.sh" || exit 1

run_global() {
    SELF_NS="$(readlink /proc/self/ns/mnt 2>/dev/null || echo unknown)"
    INIT_NS="$(readlink /proc/1/ns/mnt 2>/dev/null || echo unknown2)"
    if [ "$SELF_NS" != "unknown" ] && [ "$SELF_NS" = "$INIT_NS" ]; then
        "$@"
        return $?
    fi
    if [ -x /system/bin/nsenter ]; then
        /system/bin/nsenter -t 1 -m "$@"
        return $?
    fi
    if [ -x /system/bin/toybox ]; then
        /system/bin/toybox nsenter -t 1 -m "$@"
        return $?
    fi
    if command -v nsenter >/dev/null 2>&1; then
        nsenter -t 1 -m "$@"
        return $?
    fi
    return 127
}

count_global_mounts() {
    TARGET="$1"
    run_global /system/bin/cat /proc/self/mountinfo 2>/dev/null | (
        COUNT=0
        while IFS=' ' read -r _ _ _ _ MNT _rest; do
            if [ "$MNT" = "$TARGET" ]; then
                COUNT=$((COUNT + 1))
            fi
        done
        echo "$COUNT"
    )
}

is_bootanim_running() {
    [ "$(/system/bin/getprop init.svc.bootanim 2>/dev/null)" = "running" ]
}

cleanup_mounts_silent() {
    if [ -f "$PID_FILE" ]; then
        WPID="$(cat "$PID_FILE" 2>/dev/null)"
        case "$WPID" in
            ''|*[!0-9]*) ;;
            *)
                if [ "$WPID" != "$$" ]; then
                    kill "$WPID" 2>/dev/null || true
                fi
                ;;
        esac
        rm -f "$PID_FILE"
    fi

    /system/bin/setprop ctl.stop bootanim 2>/dev/null || true

    if [ -f "$MARKER_FILE" ]; then
        while IFS= read -r TARGET || [ -n "$TARGET" ]; do
            [ -n "$TARGET" ] || continue
            is_valid_bootanimation_path "$TARGET" || continue
            run_global /system/bin/umount "$TARGET" 2>/dev/null || run_global /system/bin/umount -l "$TARGET" 2>/dev/null || true
            rm -f "$MODDIR$TARGET.bas-preview" "$MODDIR$TARGET.bas-preview.tmp" 2>/dev/null || true
        done < "$MARKER_FILE"
        rm -f "$MARKER_FILE"
    fi

    if saved_paths_are_valid "$CACHE_FILE"; then
        while IFS= read -r TARGET || [ -n "$TARGET" ]; do
            [ -n "$TARGET" ] || continue
            rm -f "$MODDIR$TARGET.bas-preview" "$MODDIR$TARGET.bas-preview.tmp" 2>/dev/null || true
        done < "$CACHE_FILE"
    fi
}

stop_preview() {
    cleanup_mounts_silent
    exit 0
}

start_preview() {
    SOURCE_ZIP="$1"
    TIMEOUT_SEC="${2:-15}"

    case "$TIMEOUT_SEC" in
        ''|*[!0-9]*) TIMEOUT_SEC=15 ;;
    esac
    if [ "$TIMEOUT_SEC" -lt 3 ]; then TIMEOUT_SEC=3; fi
    if [ "$TIMEOUT_SEC" -gt 60 ]; then TIMEOUT_SEC=60; fi

    if [ -z "$SOURCE_ZIP" ] || [ ! -f "$SOURCE_ZIP" ]; then
        echo "ERROR: Preview animation file not found."
        exit 1
    fi

    if ! saved_paths_are_valid "$CACHE_FILE"; then
        echo "ERROR: Boot animation path cache missing or invalid."
        exit 1
    fi

    if [ -f "$MARKER_FILE" ]; then
        if is_bootanim_running; then
            echo "ERROR: Preview already active."
            exit 2
        fi
        cleanup_mounts_silent
    fi

    FIRST_PATH=""
    TARGETS_TMP="$MODDIR/.preview_targets.$$"
    : > "$TARGETS_TMP"

    while IFS= read -r TARGET || [ -n "$TARGET" ]; do
        [ -n "$TARGET" ] || continue
        is_valid_bootanimation_path "$TARGET" || continue
        if run_global /system/bin/test -f "$TARGET" 2>/dev/null; then
            if [ -z "$FIRST_PATH" ]; then
                FIRST_PATH="$TARGET"
            fi
            printf '%s\n' "$TARGET" >> "$TARGETS_TMP"
        fi
    done < "$CACHE_FILE"

    if [ -z "$FIRST_PATH" ]; then
        rm -f "$TARGETS_TMP"
        echo "ERROR: No live bootanimation target found in global mount namespace."
        exit 1
    fi

    SHADOW="$MODDIR$FIRST_PATH.bas-preview"
    SHADOW_TMP="$SHADOW.tmp"
    mkdir -p "$(dirname "$SHADOW")" || {
        rm -f "$TARGETS_TMP"
        exit 1
    }
    rm -f "$SHADOW_TMP" "$SHADOW"
    if ! cp -f "$SOURCE_ZIP" "$SHADOW_TMP"; then
        rm -f "$TARGETS_TMP"
        echo "ERROR: Could not stage preview file."
        exit 1
    fi
    chmod 644 "$SHADOW_TMP" 2>/dev/null || true
    chcon u:object_r:system_file:s0 "$SHADOW_TMP" 2>/dev/null || true
    mv -f "$SHADOW_TMP" "$SHADOW" || {
        rm -f "$SHADOW_TMP" "$TARGETS_TMP"
        echo "ERROR: Could not commit preview shadow file."
        exit 1
    }

    : > "$MARKER_FILE"
    chmod 600 "$MARKER_FILE" 2>/dev/null || true

    MOUNT_FAILED=0
    while IFS= read -r TARGET || [ -n "$TARGET" ]; do
        [ -n "$TARGET" ] || continue
        BEFORE="$(count_global_mounts "$TARGET")"
        case "$BEFORE" in ''|*[!0-9]*) BEFORE=0 ;; esac
        if ! run_global /system/bin/mount -o bind "$SHADOW" "$TARGET" 2>/dev/null; then
            MOUNT_FAILED=1
            break
        fi
        printf '%s\n' "$TARGET" >> "$MARKER_FILE"
        AFTER="$(count_global_mounts "$TARGET")"
        case "$AFTER" in ''|*[!0-9]*) AFTER=0 ;; esac
        if [ "$AFTER" -le "$BEFORE" ] || ! run_global /system/bin/cmp -s "$SHADOW" "$TARGET" 2>/dev/null; then
            MOUNT_FAILED=1
            break
        fi
    done < "$TARGETS_TMP"
    rm -f "$TARGETS_TMP"

    if [ "$MOUNT_FAILED" -ne 0 ]; then
        cleanup_mounts_silent
        echo "ERROR: Failed to bind-mount preview in global namespace."
        exit 1
    fi

    if ! /system/bin/setprop ctl.start bootanim 2>/dev/null; then
        cleanup_mounts_silent
        echo "ERROR: Failed to start bootanim service."
        exit 1
    fi

    (
        sleep "$TIMEOUT_SEC"
        rm -f "$PID_FILE"
        /system/bin/sh "$MODDIR/preview.sh" stop >/dev/null 2>&1
    ) </dev/null >/dev/null 2>&1 &
    printf '%s\n' "$!" > "$PID_FILE"

    echo "OK: Preview started for ${TIMEOUT_SEC}s."
    exit 0
}

status_preview() {
    if [ -f "$MARKER_FILE" ]; then
        if is_bootanim_running; then
            echo "ACTIVE=1"
        else
            cleanup_mounts_silent
            echo "ACTIVE=0"
        fi
    else
        echo "ACTIVE=0"
    fi
    exit 0
}

case "$ACTION" in
    start) start_preview "$2" "$3" ;;
    stop) stop_preview ;;
    status) status_preview ;;
    *)
        echo "Usage: preview.sh {start <zip> [timeout]|stop|status}"
        exit 1
        ;;
esac
