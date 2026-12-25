#!/bin/bash
#
# Makes the screenshots for the gallery in README.md.
#
#   tools/screenshot_gallery.sh <output directory>
#
# It starts two copies of the app (Alice and Bob) on two invisible
# screens. Each copy has its own empty home directory, so your own
# TRIfA data is never touched. Alice adds Bob as a friend, makes a
# group and invites Bob. Both write some messages. Screenshots of
# Alice's window are saved as
#
#   <output directory>/gallery_linux_<number>_<name>.png
#
# The app is not clicked at screen positions. It is told what to do by
# name, through the UI test automation (see UiTestAutomation.kt). That
# only works in a TEST BUILD, so before this script the source must be
# changed like the CI does it:
#
#   sed -i -e 's#UI_TEST_AUTOMATION_ENABLED = false#UI_TEST_AUTOMATION_ENABLED = true#' \
#       src/main/kotlin/com/zoffcc/applications/trifa/uitest/UiTestAutomation.kt
#
# Needs: Linux, java 17, Xvfb, ImageMagick ("import", "mogrify").
# The two copies find each other in the local network, no internet is needed.

set -u

OUT_DIR="${1:-}"
if [ -z "$OUT_DIR" ]; then
    echo "usage: $0 <output directory>"
    exit 1
fi

REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
WORK_DIR="${GALLERY_WORK_DIR:-/tmp/trifa_gallery}"
JAVA_BIN="${GALLERY_JAVA:-java}"
# HINT: the mouse pointer of an invisible screen rests in the middle of the
#       screen. The screen is made much higher than the app window, so the
#       pointer is below the window and no tooltip or hover button shows up
#       in a screenshot. The screenshots only keep the part with the window.
SCREEN_SIZE="1280x2000"
WINDOW_WIDTH="1280.0"
WINDOW_HEIGHT="900.0"
WINDOW_AREA="1280x900+0+0"
PASSWORD="gallery-passW3rd"
# how long one command may take before the script gives up (seconds)
COMMAND_TIMEOUT_S=60
# how long the script waits for Tox to write its Tox ID after the start (seconds)
TOXID_TIMEOUT_S=120
# pauses that let the two copies find each other and deliver things (seconds)
WAIT_FRIEND_CONNECT_S=40
WAIT_GROUP_JOIN_S=25
WAIT_MESSAGE_S=5
WAIT_SCREEN_S=3

ALICE_DISPLAY=81
BOB_DISPLAY=82
SHOT_NUMBER=0

mkdir -p "$OUT_DIR" || exit 1
OUT_DIR="$(cd "$OUT_DIR" && pwd)"

stop_all()
{
    for name in alice bob; do
        for what in app xvfb; do
            if [ -f "$WORK_DIR/$name/$what.pid" ]; then
                kill "$(cat "$WORK_DIR/$name/$what.pid")" 2>/dev/null
            fi
        done
    done
}

fail()
{
    echo "ERROR: $1"
    for name in alice bob; do
        echo "---- last lines of the log of $name ----"
        tail -n 30 "$WORK_DIR/$name/app.log" 2>/dev/null
        echo "---- UI test results of $name ----"
        cat "$WORK_DIR/$name/ui_test_results.txt" 2>/dev/null
    done
    stop_all
    exit 1
}

# start_client <name> <display number>
start_client()
{
    local name="$1"
    local display="$2"
    local dir="$WORK_DIR/$name"
    local prefs_dir="$dir/home/.java/.userPrefs/com/zoffcc/applications/trifa"

    rm -rf "$dir"
    mkdir -p "$dir/home/tmp" "$prefs_dir" || fail "can not create $dir"

    # HINT: the window fills the invisible screen. IPv6 is switched off
    #       because many test machines have no IPv6.
    {
        echo '<?xml version="1.0" encoding="UTF-8" standalone="no"?>'
        echo '<!DOCTYPE map SYSTEM "http://java.sun.com/dtd/preferences.dtd">'
        echo '<map MAP_XML_VERSION="1.0">'
        echo '  <entry key="tox.settings.ipv6" value="false"/>'
        echo '  <entry key="main.window.position.x" value="0.0"/>'
        echo '  <entry key="main.window.position.y" value="0.0"/>'
        echo "  <entry key=\"main.window.size.width\" value=\"$WINDOW_WIDTH\"/>"
        echo "  <entry key=\"main.window.size.height\" value=\"$WINDOW_HEIGHT\"/>"
        echo '</map>'
    } > "$prefs_dir/prefs.xml"

    Xvfb ":$display" -screen 0 "${SCREEN_SIZE}x24" > "$dir/xvfb.log" 2>&1 &
    echo $! > "$dir/xvfb.pid"
    sleep 2

    # HINT: the app reads ui_test_commands.txt from the directory it is started in
    (
        cd "$dir" || exit 1
        HOME="$dir/home" DISPLAY=":$display" "$JAVA_BIN" \
            -Djava.io.tmpdir="$dir/home/tmp" \
            -Duser.home="$dir/home" \
            -Djava.util.prefs.userRoot="$dir/home" \
            -Dcompose.application.resources.dir="$REPO_DIR/resources/common" \
            -Dskiko.renderApi=SOFTWARE \
            -cp "$CLASSPATH_FOR_APP" TrifaMainKt > "$dir/app.log" 2>&1 &
        echo $! > "$dir/app.pid"
    )
}

# run <name> <command>   example: run alice "click tox_start_stop"
# Sends one command to the app and waits until the app has done it.
run()
{
    local name="$1"
    local command="$2"
    local dir="$WORK_DIR/$name"
    local results="$dir/ui_test_results.txt"
    local lines_before=0
    local lines_now=0
    local waited=0

    if [ -f "$results" ]; then
        lines_before=$(wc -l < "$results")
    fi
    echo "$command" >> "$dir/ui_test_commands.txt"
    while [ "$waited" -lt "$COMMAND_TIMEOUT_S" ]; do
        sleep 1
        waited=$((waited + 1))
        if [ -f "$results" ]; then
            lines_now=$(wc -l < "$results")
            if [ "$lines_now" -gt "$lines_before" ]; then
                if tail -n 1 "$results" | grep -q "^OK "; then
                    echo "$name: $(tail -n 1 "$results")"
                    return 0
                fi
                fail "$name: command failed: $(tail -n 1 "$results")"
            fi
        fi
    done
    fail "$name: no answer to the command: $command"
}

# shot <short name> [trim]   saves a numbered screenshot of Alice's app window.
# With "trim" the whole screen is taken and the empty border around the
# window is cut off (for the small welcome window).
shot()
{
    local number
    local file
    SHOT_NUMBER=$((SHOT_NUMBER + 1))
    number=$(printf '%03d' "$SHOT_NUMBER")
    file="$OUT_DIR/gallery_linux_${number}_$1.png"
    sleep "$WAIT_SCREEN_S"
    DISPLAY=":$ALICE_DISPLAY" import -window root "$file" || fail "screenshot $1 failed"
    if [ "${2:-}" = "trim" ]; then
        mogrify -trim +repage "$file" || fail "trimming screenshot $1 failed"
    else
        mogrify -crop "$WINDOW_AREA" +repage "$file" || fail "cutting screenshot $1 failed"
    fi
    echo "saved gallery_linux_${number}_$1.png"
}

# wait_for_toxid <name>   prints the Tox ID once Tox has started
wait_for_toxid()
{
    local file="$WORK_DIR/$1/home/.local/share/trifa_material/toxid.txt"
    local waited=0
    while [ "$waited" -lt "$TOXID_TIMEOUT_S" ]; do
        if [ -s "$file" ]; then
            cat "$file"
            return 0
        fi
        sleep 1
        waited=$((waited + 1))
    done
    return 1
}

# ---------------------------------------------------------------------------

if ! grep -q "UI_TEST_AUTOMATION_ENABLED = true" \
    "$REPO_DIR/src/main/kotlin/com/zoffcc/applications/trifa/uitest/UiTestAutomation.kt"; then
    echo "ERROR: this is not a test build. See the comment at the top of $0"
    exit 1
fi

cd "$REPO_DIR" || exit 1
./gradlew -q -I tools/screenshot_gallery.init.gradle classes processResources galleryClasspath \
    || { echo "ERROR: gradle build failed"; exit 1; }
CLASSPATH_FOR_APP="$(cat "$REPO_DIR/build/gallery_classpath.txt")"

stop_all
start_client alice "$ALICE_DISPLAY"
start_client bob "$BOB_DISPLAY"
sleep 15

# ---- first start: welcome window, start Tox, set a password ----
shot welcome trim
for name in alice bob; do
    run "$name" "click intro_start"
done
shot main_window_stopped
for name in alice bob; do
    run "$name" "click tox_start_stop"
    run "$name" "type set_password_new $PASSWORD"
    run "$name" "type set_password_confirm $PASSWORD"
done
shot set_password
for name in alice bob; do
    run "$name" "click set_password_ok"
done

BOB_TOXID="$(wait_for_toxid bob)" || fail "bob: Tox did not start"
wait_for_toxid alice > /dev/null || fail "alice: Tox did not start"
sleep "$WAIT_MESSAGE_S"

# ---- Alice adds Bob as a friend ----
run alice "click sidebar_addfriend"
run alice "type add_friend_toxid $BOB_TOXID"
shot add_friend
run alice "click add_friend_ok"
sleep "$WAIT_FRIEND_CONNECT_S"

# ---- Alice makes a group and invites Bob ----
run alice "click sidebar_addgroup"
run alice "type add_group_new_name Gallery Group"
shot add_group
run alice "click add_group_create"
sleep "$WAIT_MESSAGE_S"
run alice "click invite_first_contact_to_first_group"
sleep "$WAIT_GROUP_JOIN_S"

# ---- friend chat ----
# HINT: the app gives every user a random name. "alice" and "bob" are
#       only the names of the two copies in this script, so the messages
#       must not use them: nobody in the pictures is called Alice or Bob
for name in alice bob; do
    run "$name" "click sidebar_contacts"
    run "$name" "click select_first_contact"
done
run bob "type friend_message_input Hello, good to see you here"
run bob "click friend_message_send"
sleep "$WAIT_MESSAGE_S"
run alice "type friend_message_input Hi! Nice to see you too"
run alice "click friend_message_send"
run bob "type friend_message_input Tox works without any server"
run bob "click friend_message_send"
sleep "$WAIT_MESSAGE_S"
shot friend_chat
run alice "click friend_emoji_toggle"
shot emoji_picker
run alice "click friend_emoji_toggle"

# ---- group chat ----
for name in alice bob; do
    run "$name" "click sidebar_groups"
    run "$name" "click select_first_group"
done
sleep "$WAIT_MESSAGE_S"
run bob "type group_message_input Hello group"
run bob "click group_message_send"
sleep "$WAIT_MESSAGE_S"
run alice "type group_message_input Welcome to the group"
run alice "click group_message_send"
sleep "$WAIT_MESSAGE_S"
shot group_chat

# ---- private chat inside the group ----
run alice "click group_private_chat_with_first_peer"
run alice "type group_message_input This message is only for you"
run alice "click group_message_send"
sleep "$WAIT_MESSAGE_S"
shot group_private_chat
run alice "click group_private_unlock"

# ---- the other screens ----
run alice "click sidebar_settings"
shot settings
run alice "click sidebar_netprofiler"
sleep "$WAIT_MESSAGE_S"
shot tox_profiler
run alice "click sidebar_about"
shot about

stop_all
echo "done. The screenshots are in $OUT_DIR"
