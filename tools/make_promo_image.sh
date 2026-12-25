#!/bin/bash
#
# Makes the promo image of the app from a screenshot of the app window.
#
#   usage: tools/make_promo_image.sh <window screenshot .png> <promo image .png>
#
# The picture is 1920x1080: on the left the logo, the name, a short
# text and the address of the project, on the right the app window with
# round corners and a soft shadow, all on a pink to blue background.
#
# It only needs ImageMagick ("convert" and "identify"). The font and the
# logo are taken from this repository.
#
# The CI workflow .github/workflows/promo_image.yml runs this script.

# stop at the first command that fails
set -e

if [ "$#" != "2" ]
then
    echo "usage: $0 <window screenshot .png> <promo image .png>"
    exit 1
fi

window_screenshot="$1"
promo_image="$2"

# the directory of the repository (one above the directory of this script)
repo_dir="$(cd "$(dirname "$0")/.." && pwd)"
font_file="$repo_dir/src/main/resources/fonts/NotoSans-Regular.ttf"
# the logo alone, without a tile (made by tools/make_app_icons.sh)
icon_file="$repo_dir/images/logo/trifa_logo.png"

for needed_file in "$window_screenshot" "$font_file" "$icon_file"
do
    if [ ! -f "$needed_file" ]
    then
        echo "file not found: $needed_file"
        exit 1
    fi
done

# ---------- sizes, colors and texts (change the look here) ----------
canvas_size="1920x1080"
background_color_left="#E3A6E8"
background_color_right="#86CDEA"
# the app window is made to fit into this box, it keeps its shape
window_box="1220x900"
window_corner_radius=14
window_gap_right=50
shadow_color="#3A2A6A"
# shadow: darkness in percent, blur, x offset, y offset
shadow_settings="45x34+0+26"
text_left=64
# the logo is made to fit into this box, it keeps its shape
icon_size="150x150"
icon_top=250
name_text="TRIfA"
name_top=420
name_font_size=88
name_color="#1C1B22"
tagline_text="Encrypted chat and calls.\nNo account. No server."
tagline_top=545
tagline_font_size=32
tagline_color="#2B2540"
# the address stands in a light box, so it is easy to read.
# The box is made as wide as the text, plus the padding on each side
address_text="github.com/zoff99/trifa_material"
address_top=680
address_font_size=28
address_color="#1C1B22"
address_box_color="#FFFFFFB0"
address_box_padding_x=18
address_box_padding_y=12
address_box_corner_radius=14
# --------------------------------------------------------------------

work_dir="$(mktemp -d)"
# remove the work directory when the script ends, also after an error
trap 'rm -rf "$work_dir"' EXIT

# 1. the background: a gradient from left to right
#    (ImageMagick makes gradients from top to bottom, so it is made
#     turned by 90 degrees and then rotated)
convert -size 1080x1920 gradient:"$background_color_left"-"$background_color_right" \
    -rotate -90 "$work_dir/background.png"

# 2. the app window: fit it into the box and cut its corners round
convert "$window_screenshot" -filter Lanczos -resize "$window_box" "$work_dir/window.png"
window_width="$(identify -format '%w' "$work_dir/window.png")"
window_height="$(identify -format '%h' "$work_dir/window.png")"
convert -size "${window_width}x${window_height}" xc:black -fill white \
    -draw "roundrectangle 0,0 $((window_width - 1)),$((window_height - 1)) $window_corner_radius,$window_corner_radius" \
    "$work_dir/window_mask.png"
convert "$work_dir/window.png" "$work_dir/window_mask.png" \
    -alpha off -compose CopyOpacity -composite "$work_dir/window_round.png"

# 3. a soft shadow below the app window
convert "$work_dir/window_round.png" \
    \( +clone -background "$shadow_color" -shadow "$shadow_settings" \) \
    +swap -background none -layers merge +repage "$work_dir/window_shadow.png"

# 4. the box around the address: measure how wide and high the text is
address_width="$(convert -font "$font_file" -pointsize "$address_font_size" label:"$address_text" -format '%w' info:)"
address_height="$(convert -font "$font_file" -pointsize "$address_font_size" label:"$address_text" -format '%h' info:)"
address_box_left="$text_left"
address_box_top="$((address_top - address_box_padding_y))"
address_box_right="$((text_left + address_width + 2 * address_box_padding_x))"
address_box_bottom="$((address_top + address_height + address_box_padding_y))"
address_box="$address_box_left,$address_box_top $address_box_right,$address_box_bottom"

# 5. put everything together
convert "$work_dir/background.png" \
    "$work_dir/window_shadow.png" -gravity east -geometry "+${window_gap_right}+10" -composite \
    \( "$icon_file" -resize "$icon_size" \) -gravity northwest -geometry "+${text_left}+${icon_top}" -composite \
    -fill "$address_box_color" \
    -draw "roundrectangle $address_box $address_box_corner_radius,$address_box_corner_radius" \
    -font "$font_file" -gravity northwest \
    -fill "$name_color" -pointsize "$name_font_size" -annotate "+${text_left}+${name_top}" "$name_text" \
    -fill "$tagline_color" -pointsize "$tagline_font_size" -annotate "+$((text_left + 2))+${tagline_top}" "$tagline_text" \
    -fill "$address_color" -pointsize "$address_font_size" -annotate "+$((text_left + address_box_padding_x))+${address_top}" "$address_text" \
    -depth 8 "$promo_image"

echo "promo image written to: $promo_image"
