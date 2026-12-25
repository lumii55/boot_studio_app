#!/system/bin/sh

MODDIR="${0%/*}"
AUTO_DIR="$MODDIR/automation"
OBJ_DIR="$MODDIR/objects"
CONF_FILE="$AUTO_DIR/rotation.conf"
POOL_FILE="$AUTO_DIR/rotation_pool.tsv"
SHUFFLE_FILE="$AUTO_DIR/shuffle_bag.tsv"
QUEUE_FILE="$AUTO_DIR/queue.tsv"
OVERRIDE_FILE="$AUTO_DIR/override.tsv"
CURRENT_FILE="$AUTO_DIR/current_boot.tsv"
NEXT_FILE="$AUTO_DIR/next_boot.tsv"
ACTIVITY_FILE="$AUTO_DIR/activity.tsv"
MAX_ACTIVITY=50

[ -d "$AUTO_DIR" ] || exit 0

NOW_MS="$(date +%s 2>/dev/null || echo 0)000"

append_activity() {
    A_OBJ="$1"
    A_NAME="$2"
    A_SRC="$3"
    A_STATUS="$4"
    mkdir -p "$AUTO_DIR"
    printf '%s\t%s\t%s\t%s\t%s\n' "$NOW_MS" "$A_OBJ" "$A_NAME" "$A_SRC" "$A_STATUS" >> "$ACTIVITY_FILE"
    if [ -f "$ACTIVITY_FILE" ]; then
        tail -n "$MAX_ACTIVITY" "$ACTIVITY_FILE" > "$ACTIVITY_FILE.tmp" && mv -f "$ACTIVITY_FILE.tmp" "$ACTIVITY_FILE"
    fi
}

if [ -s "$CURRENT_FILE" ]; then
    IFS='	' read -r CUR_OBJ CUR_NAME CUR_SRC < "$CURRENT_FILE"
    if [ -n "$CUR_OBJ" ]; then
        append_activity "$CUR_OBJ" "$CUR_NAME" "${CUR_SRC:-automation}" "completed"
    fi
fi

random_index() {
    COUNT="$1"
    if [ "$COUNT" -le 1 ]; then
        echo 1
        return 0
    fi
    RVAL=""
    if [ -r /dev/urandom ]; then
        RVAL="$(od -An -N2 -tu2 /dev/urandom 2>/dev/null | tr -dc '0-9')"
    fi
    if [ -z "$RVAL" ]; then
        RVAL="$(date +%s 2>/dev/null || echo 1)"
        RVAL=$(( RVAL & 32767 ))
    fi
    echo $(( (RVAL % COUNT) + 1 ))
}

ENABLED=0
PAUSED=0
MODE="sequential"
LAST_INDEX=0

if [ -f "$CONF_FILE" ]; then
    while IFS='=' read -r K V || [ -n "$K" ]; do
        case "$K" in
            ENABLED) ENABLED="$V" ;;
            PAUSED) PAUSED="$V" ;;
            MODE) MODE="$V" ;;
            LAST_INDEX) LAST_INDEX="$V" ;;
        esac
    done < "$CONF_FILE"
fi

save_conf() {
    printf 'ENABLED=%s\nPAUSED=%s\nMODE=%s\nLAST_INDEX=%s\n' "$ENABLED" "$PAUSED" "$MODE" "$LAST_INDEX" > "$CONF_FILE.tmp" && mv -f "$CONF_FILE.tmp" "$CONF_FILE"
}

PICKED_OBJ=""
PICKED_NAME=""
PICKED_SRC=""

if [ -s "$OVERRIDE_FILE" ]; then
    IFS='	' read -r PICKED_OBJ PICKED_NAME < "$OVERRIDE_FILE"
    rm -f "$OVERRIDE_FILE"
    if [ -n "$PICKED_OBJ" ]; then
        PICKED_SRC="override"
    fi
fi

if [ -z "$PICKED_OBJ" ] && [ -s "$QUEUE_FILE" ]; then
    IFS='	' read -r PICKED_OBJ PICKED_NAME < "$QUEUE_FILE"
    tail -n +2 "$QUEUE_FILE" > "$QUEUE_FILE.tmp" && mv -f "$QUEUE_FILE.tmp" "$QUEUE_FILE"
    if [ -n "$PICKED_OBJ" ]; then
        PICKED_SRC="queue"
    fi
fi

if [ -z "$PICKED_OBJ" ] && [ "$ENABLED" = "1" ] && [ "$PAUSED" != "1" ] && [ -s "$POOL_FILE" ]; then
    TOTAL="$(wc -l < "$POOL_FILE" | tr -dc '0-9')"
    if [ -n "$TOTAL" ] && [ "$TOTAL" -gt 0 ]; then
        case "$MODE" in
            random)
                IDX="$(random_index "$TOTAL")"
                LINE="$(sed -n "${IDX}p" "$POOL_FILE")"
                IFS='	' read -r PICKED_OBJ PICKED_NAME <<EOF
$LINE
EOF
                LAST_INDEX="$IDX"
                save_conf
                PICKED_SRC="rotation"
                ;;
            shuffle)
                if [ ! -s "$SHUFFLE_FILE" ]; then
                    cp -f "$POOL_FILE" "$SHUFFLE_FILE"
                fi
                BAG_COUNT="$(wc -l < "$SHUFFLE_FILE" | tr -dc '0-9')"
                if [ -n "$BAG_COUNT" ] && [ "$BAG_COUNT" -gt 0 ]; then
                    IDX="$(random_index "$BAG_COUNT")"
                    LINE="$(sed -n "${IDX}p" "$SHUFFLE_FILE")"
                    IFS='	' read -r PICKED_OBJ PICKED_NAME <<EOF
$LINE
EOF
                    sed "${IDX}d" "$SHUFFLE_FILE" > "$SHUFFLE_FILE.tmp" && mv -f "$SHUFFLE_FILE.tmp" "$SHUFFLE_FILE"
                    PICKED_SRC="rotation"
                fi
                ;;
            *)
                case "$LAST_INDEX" in
                    ''|*[!0-9]*) LAST_INDEX=0 ;;
                esac
                IDX=$(( LAST_INDEX + 1 ))
                if [ "$IDX" -gt "$TOTAL" ]; then
                    IDX=1
                fi
                LINE="$(sed -n "${IDX}p" "$POOL_FILE")"
                IFS='	' read -r PICKED_OBJ PICKED_NAME <<EOF
$LINE
EOF
                LAST_INDEX="$IDX"
                save_conf
                PICKED_SRC="rotation"
                ;;
        esac
    fi
fi

if [ -z "$PICKED_OBJ" ]; then
    rm -f "$CURRENT_FILE" "$NEXT_FILE"
    exit 0
fi

case "$PICKED_OBJ" in
    *[!0-9a-fA-F]*)
        append_activity "$PICKED_OBJ" "$PICKED_NAME" "$PICKED_SRC" "invalid_object"
        rm -f "$CURRENT_FILE" "$NEXT_FILE"
        exit 1
        ;;
esac

ZIP_PATH="$OBJ_DIR/$PICKED_OBJ.zip"
if [ ! -f "$ZIP_PATH" ]; then
    append_activity "$PICKED_OBJ" "$PICKED_NAME" "$PICKED_SRC" "missing_object"
    rm -f "$CURRENT_FILE" "$NEXT_FILE"
    exit 1
fi

if BAS_SILENT_INJECT=1 /system/bin/sh "$MODDIR/inject.sh" "$ZIP_PATH" >/dev/null 2>&1; then
    printf '%s\t%s\t%s\n' "$PICKED_OBJ" "$PICKED_NAME" "$PICKED_SRC" > "$CURRENT_FILE.tmp" && mv -f "$CURRENT_FILE.tmp" "$CURRENT_FILE"
    printf '%s\t%s\t%s\t%s\n' "$PICKED_OBJ" "$PICKED_NAME" "$PICKED_SRC" "$NOW_MS" > "$NEXT_FILE.tmp" && mv -f "$NEXT_FILE.tmp" "$NEXT_FILE"
    exit 0
else
    append_activity "$PICKED_OBJ" "$PICKED_NAME" "$PICKED_SRC" "inject_failed"
    exit 1
fi
