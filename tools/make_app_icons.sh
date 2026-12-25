#!/bin/bash
#
# Makes all icon and logo pictures of the app from the SVG files in
# images/logo/. Run it again after one of those SVG files was changed,
# and commit the pictures that it writes.
#
#   usage: tools/make_app_icons.sh
#
# It needs: rsvg-convert (package librsvg2-bin), ImageMagick ("convert")
# and Python 3.
#
# The pictures that it writes:
#   src/main/resources/icon-linux.png         window and tray icon
#   src/main/resources/images/logo_trifa.png  logo on the about screen
#   src/main/resources/splash_screen.png      picture shown while the app starts
#   resources/icon-linux.png                  icon of the Linux packages
#   resources/common/icon-linux.png           icon of the notifications
#   resources/splash_screen.png               (copy of the splash picture)
#   resources/common/splash_screen.png        (copy of the splash picture)
#   resources/icon-windows.ico                icon of the Windows installer
#   resources/icon-mac.icns                   icon of the macOS app
#   images/logo/trifa_logo.png                logo alone, for the promo image

# stop at the first command that fails
set -e

# the directory of the repository (one above the directory of this script)
repo_dir="$(cd "$(dirname "$0")/.." && pwd)"
logo_dir="$repo_dir/images/logo"

# the app icon: the logo on a white tile with round corners
icon_svg="$logo_dir/trifa_icon_round.svg"
# the logo alone, without a tile
logo_svg="$logo_dir/trifa_logo.svg"

# ---------- sizes (change them here) ----------
app_icon_size=512
splash_size=640
logo_png_height=512
windows_icon_sizes="16 24 32 48 64 128 256"
mac_icon_sizes="32 64 128 256 512 1024"
# ----------------------------------------------

for needed_file in "$icon_svg" "$logo_svg"
do
    if [ ! -f "$needed_file" ]
    then
        echo "file not found: $needed_file"
        exit 1
    fi
done

work_dir="$(mktemp -d)"
# remove the work directory when the script ends, also after an error
trap 'rm -rf "$work_dir"' EXIT

# makes a square PNG of the app icon: <size in pixels> <output file>
make_icon_png()
{
    rsvg-convert -w "$1" -h "$1" "$icon_svg" -o "$2"
}

# 1. the PNG icons of the app
make_icon_png "$app_icon_size" "$repo_dir/src/main/resources/icon-linux.png"
cp "$repo_dir/src/main/resources/icon-linux.png" "$repo_dir/src/main/resources/images/logo_trifa.png"
cp "$repo_dir/src/main/resources/icon-linux.png" "$repo_dir/resources/icon-linux.png"
cp "$repo_dir/src/main/resources/icon-linux.png" "$repo_dir/resources/common/icon-linux.png"

# 2. the splash picture (three copies, the build needs it at all three places)
make_icon_png "$splash_size" "$repo_dir/src/main/resources/splash_screen.png"
cp "$repo_dir/src/main/resources/splash_screen.png" "$repo_dir/resources/splash_screen.png"
cp "$repo_dir/src/main/resources/splash_screen.png" "$repo_dir/resources/common/splash_screen.png"

# 3. the Windows icon: one file that holds the icon in several sizes
windows_png_files=""
for size in $windows_icon_sizes
do
    make_icon_png "$size" "$work_dir/windows_$size.png"
    windows_png_files="$windows_png_files $work_dir/windows_$size.png"
done
# HINT: $windows_png_files is not quoted on purpose, it is a list of files
# shellcheck disable=SC2086
convert $windows_png_files "$repo_dir/resources/icon-windows.ico"

# 4. the macOS icon
mkdir "$work_dir/mac"
for size in $mac_icon_sizes
do
    make_icon_png "$size" "$work_dir/mac/$size.png"
done
python3 "$repo_dir/tools/make_icns.py" "$repo_dir/resources/icon-mac.icns" "$work_dir/mac"

# 5. the logo alone, for the promo image
rsvg-convert -h "$logo_png_height" "$logo_svg" -o "$logo_dir/trifa_logo.png"

echo "all icons written"
