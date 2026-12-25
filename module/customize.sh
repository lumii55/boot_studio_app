#!/system/bin/sh

OLDMOD="/data/adb/modules/boot_creator"
PRESERVED=0

. "$MODPATH/path_utils.sh" || abort "- Could not load module path validation"

preserve_file() {
    SOURCE="$1"
    DESTINATION="$2"
    LABEL="${3:-$(basename "$DESTINATION")}"
    if [ -f "$SOURCE" ]; then
        if ! mkdir -p "$(dirname "$DESTINATION")"; then
            ui_print "- Warning: Could not prepare preservation for $LABEL"
            return 1
        fi
        if cp -af "$SOURCE" "$DESTINATION"; then
            PRESERVED=1
            return 0
        fi
        ui_print "- Warning: Could not preserve $LABEL"
        return 1
    fi
    return 0
}

preserve_dir() {
    SOURCE="$1"
    DESTINATION="$2"
    LABEL="${3:-$(basename "$DESTINATION")}"
    if [ -d "$SOURCE" ]; then
        if ! mkdir -p "$DESTINATION"; then
            ui_print "- Warning: Could not prepare preservation for $LABEL"
            return 1
        fi
        if cp -af "$SOURCE"/. "$DESTINATION"/; then
            PRESERVED=1
            return 0
        fi
        ui_print "- Warning: Could not preserve $LABEL"
        return 1
    fi
    return 0
}

set_perm_recursive "$MODPATH" 0 0 0755 0644
for SCRIPT in service.sh path_utils.sh rescan_paths.sh inject.sh clean.sh preview.sh rotate_boot.sh probe.sh action.sh uninstall.sh; do
    [ -f "$MODPATH/$SCRIPT" ] && set_perm "$MODPATH/$SCRIPT" 0 0 0755
done

if [ -d "$OLDMOD" ] && [ "$OLDMOD" != "$MODPATH" ]; then
    ui_print "- Preserving existing Boot Animation Studio data"

    preserve_file "$OLDMOD/saved_paths.txt" "$MODPATH/saved_paths.txt" "saved boot-animation paths" || true
    preserve_file "$OLDMOD/.paths_schema" "$MODPATH/.paths_schema" "path schema marker" || true
    preserve_file "$OLDMOD/.paths_environment" "$MODPATH/.paths_environment" "path environment marker" || true
    preserve_file "$OLDMOD/system.prop" "$MODPATH/system.prop" "sound property state" || true
    preserve_file "$OLDMOD/.compat_bind" "$MODPATH/.compat_bind" "compatibility mode setting" || true
    preserve_file "$OLDMOD/bas_module.log" "$MODPATH/bas_module.log" "module log" || true
    preserve_file "$OLDMOD/bas_module.previous.log" "$MODPATH/bas_module.previous.log" "previous module log" || true
    preserve_dir "$OLDMOD/backup" "$MODPATH/backup" "stock-animation backup vault" || true
    preserve_dir "$OLDMOD/objects" "$MODPATH/objects" "animation object vault" || true
    preserve_dir "$OLDMOD/automation" "$MODPATH/automation" "boot automation state" || true

    if [ -f "$OLDMOD/boot_server" ] || [ -f "$OLDMOD/companion.apk" ]; then
        ui_print "- Upgrading from legacy v1.x module to v2 module"
    fi

    if saved_paths_are_valid "$OLDMOD/saved_paths.txt"; then
        while IFS= read -r TARGET_PATH || [ -n "$TARGET_PATH" ]; do
            [ -n "$TARGET_PATH" ] || continue
            is_valid_bootanimation_path "$TARGET_PATH" || continue

            SOURCE="$(overlay_path_for_target "$OLDMOD" "$TARGET_PATH")"
            if [ ! -f "$SOURCE" ] && [ -f "$OLDMOD$TARGET_PATH" ]; then
                SOURCE="$OLDMOD$TARGET_PATH"
            fi
            DESTINATION="$(overlay_path_for_target "$MODPATH" "$TARGET_PATH")"

            if [ -f "$SOURCE" ]; then
                mkdir -p "$(dirname "$DESTINATION")"
                if cp -af "$SOURCE" "$DESTINATION"; then
                    PRESERVED=1
                else
                    ui_print "- Warning: Could not preserve animation overlay for $TARGET_PATH"
                fi
            fi
        done < "$OLDMOD/saved_paths.txt"
    fi

    if [ "$PRESERVED" -eq 1 ]; then
        ui_print "- Existing animations and module data preserved"
    else
        ui_print "- No existing persistent data found"
    fi
else
    ui_print "- Fresh installation detected"
fi
