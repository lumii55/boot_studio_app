#!/system/bin/sh

MODDIR="${0%/*}"
CACHE_FILE="$MODDIR/saved_paths.txt"
ENV_FILE="$MODDIR/.paths_environment"
SCHEMA_FILE="$MODDIR/.paths_schema"

. "$MODDIR/path_utils.sh" || exit 1

gp() {
    /system/bin/getprop "$1" 2>/dev/null | tr -d '\r\n'
}

WM_SIZE="$(/system/bin/wm size 2>/dev/null | grep -oE '[0-9]+x[0-9]+' | tail -n 1)"
WM_DENSITY="$(/system/bin/wm density 2>/dev/null | grep -oE '[0-9]+' | tail -n 1)"

RENDERER_PATH=""
for RBIN in /system/bin/bootanimation /vendor/bin/bootanimation; do
    if [ -f "$RBIN" ]; then
        RENDERER_PATH="$RBIN"
        break
    fi
done

AUDIO_WAV_MARKER=0
AUDIO_CONF_MARKER=0
if [ -n "$RENDERER_PATH" ]; then
    grep -aFq "audio.wav" "$RENDERER_PATH" 2>/dev/null && AUDIO_WAV_MARKER=1
    grep -aFq "audio_conf.txt" "$RENDERER_PATH" 2>/dev/null && AUDIO_CONF_MARKER=1
fi

QMG_DETECTED=0
for QDIR in /system/media /product/media /oem/media /vendor/media /odm/media; do
    if [ -f "$QDIR/bootsamsung.qmg" ] || [ -f "$QDIR/bootsamsungloop.qmg" ]; then
        QMG_DETECTED=1
        break
    fi
done

GLOBAL_MOUNT=0
SELF_NS="$(readlink /proc/self/ns/mnt 2>/dev/null || echo unknown)"
INIT_NS="$(readlink /proc/1/ns/mnt 2>/dev/null || echo unknown2)"
if [ "$SELF_NS" != "unknown" ] && [ "$SELF_NS" = "$INIT_NS" ]; then
    GLOBAL_MOUNT=1
elif [ -x /system/bin/nsenter ] || [ -x /system/bin/toybox ] || command -v nsenter >/dev/null 2>&1; then
    GLOBAL_MOUNT=1
fi

CUSTOM_APPLIED=0
if saved_paths_are_valid "$CACHE_FILE"; then
    while IFS= read -r P || [ -n "$P" ]; do
        [ -n "$P" ] || continue
        OVERLAY_P="$(overlay_path_for_target "$MODDIR" "$P")"
        if [ -f "$OVERLAY_P" ] || [ -f "$MODDIR$P" ]; then
            CUSTOM_APPLIED=1
            break
        fi
    done < "$CACHE_FILE"
fi

dir_kb() {
    if [ -d "$1" ]; then
        set -- $(du -sk "$1" 2>/dev/null)
        case "$1" in
            ''|*[!0-9]*) echo 0 ;;
            *) echo "$1" ;;
        esac
    else
        echo 0
    fi
}

echo "MANUFACTURER=$(gp ro.product.manufacturer)"
echo "BRAND=$(gp ro.product.brand)"
echo "MODEL=$(gp ro.product.model)"
echo "DEVICE=$(gp ro.product.device)"
echo "ANDROID=$(gp ro.build.version.release)"
echo "SDK=$(gp ro.build.version.sdk)"
echo "BUILD_ID=$(gp ro.build.id)"
echo "BUILD_DISPLAY=$(gp ro.build.display.id)"
echo "SECURITY_PATCH=$(gp ro.build.version.security_patch)"
echo "SLOT=$(gp ro.boot.slot_suffix)"
echo "RESOLUTION=$WM_SIZE"
echo "DENSITY_DPI=$WM_DENSITY"
echo "PLAY_SOUND_PROP=$(gp persist.sys.bootanim.play_sound)"
echo "SET_VOLUME_PROP=$(gp ro.bootanim.set_volume)"
echo "RENDERER_PATH=$RENDERER_PATH"
echo "AUDIO_WAV_MARKER=$AUDIO_WAV_MARKER"
echo "AUDIO_CONF_MARKER=$AUDIO_CONF_MARKER"
echo "QMG_DETECTED=$QMG_DETECTED"
COMPAT_BIND=0
[ -f "$MODDIR/.compat_bind" ] && COMPAT_BIND=1

echo "GLOBAL_MOUNT_ACCESS=$GLOBAL_MOUNT"
echo "CUSTOM_APPLIED=$CUSTOM_APPLIED"
echo "COMPAT_BIND=$COMPAT_BIND"
echo "PATH_SCHEMA=$(cat "$SCHEMA_FILE" 2>/dev/null)"
echo "PATH_ENV_STATUS=$(path_environment_status "$ENV_FILE")"
echo "BACKUP_KB=$(dir_kb "$MODDIR/backup")"
echo "OBJECTS_KB=$(dir_kb "$MODDIR/objects")"
echo "STAGING_KB=$(dir_kb "$MODDIR/staging")"
echo "TOTAL_KB=$(dir_kb "$MODDIR")"

if saved_paths_are_valid "$CACHE_FILE"; then
    while IFS= read -r P || [ -n "$P" ]; do
        [ -n "$P" ] || continue
        OVERLAY_P="$(overlay_path_for_target "$MODDIR" "$P")"
        G=0; [ -f "$P" ] && G=1
        O=0; if [ -f "$OVERLAY_P" ] || [ -f "$MODDIR$P" ]; then O=1; fi
        B=0; [ -f "$MODDIR/backup$P" ] && B=1
        echo "TARGET=$P|$G|$O|$B"
    done < "$CACHE_FILE"
fi
