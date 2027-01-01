#! /bin/sh
#
# update the Noto fonts in src/main/resources/fonts/
#
#   NotoColorEmoji.ttf                    <- latest from googlefonts/noto-emoji
#   Noto-COLRv1_normal_chars_removed.ttf  <- rebuilt from the latest Noto-COLRv1.ttf
#                                            with all normal chars (SPACE, numbers, ...) removed
#   NotoSans-Regular.ttf                  <- only with --with-noto-sans
#   NotoSans-SemiBold.ttf                 <- only with --with-noto-sans
#
# usage:
#   tools/update_noto_fonts.sh [--with-noto-sans] [--keep-space]
#
# needs: python3, fonttools (pip install fonttools)
# or run it in docker, then nothing needs to be installed:  tools/update_noto_fonts_docker.sh
#
# optional environment variables:
#   NOTO_EMOJI_REF       branch or tag of noto-emoji (default: main), e.g. v2026-09-24-unicode18_0
#   NOTO_EMOJI_BASE_URL  default: https://github.com/googlefonts/noto-emoji/raw/$NOTO_EMOJI_REF
#   NOTO_SANS_URL        url of the Noto Sans variable font (default: from github.com/google/fonts)
#   PYTHON               python interpreter (default: python3)

set -e

_HOME2_=$(dirname "$0")
_HOME_=$(cd "$_HOME2_";pwd)
basedir=$(cd "$_HOME_""/../";pwd)
fontdir="$basedir""/src/main/resources/fonts"
tool="$_HOME_""/noto_font_tool.py"

PYTHON="${PYTHON:-python3}"
NOTO_EMOJI_REF="${NOTO_EMOJI_REF:-main}"
NOTO_EMOJI_BASE_URL="${NOTO_EMOJI_BASE_URL:-https://github.com/googlefonts/noto-emoji/raw/$NOTO_EMOJI_REF}"
NOTO_SANS_URL="${NOTO_SANS_URL:-https://github.com/google/fonts/raw/main/ofl/notosans/NotoSans%5Bwdth%2Cwght%5D.ttf}"

with_noto_sans=0
strip_args=""
for arg in "$@"; do
    case "$arg" in
        --with-noto-sans) with_noto_sans=1 ;;
        --keep-space) strip_args="--keep-space" ;;
        *) echo "usage: $0 [--with-noto-sans] [--keep-space]"; exit 1 ;;
    esac
done

"$PYTHON" -c 'import fontTools' 2>/dev/null || {
    echo "ERROR: fonttools is missing, install it with: pip install fonttools"
    exit 1
}

tmpdir=$(mktemp -d)
trap 'rm -Rf "$tmpdir"' EXIT

download() {
    # download <url> <outfile>
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL --retry 3 -o "$2" "$1"
    elif command -v wget >/dev/null 2>&1; then
        wget -q -O "$2" "$1"
    else
        # no curl and no wget (e.g. inside the python docker image)
        "$PYTHON" -c 'import sys, urllib.request; urllib.request.urlretrieve(sys.argv[1], sys.argv[2])' "$1" "$2"
    fi
}

download_emoji_font() {
    # the fonts moved from fonts/ to 2D/fonts/ in the noto-emoji repo, older tags still use fonts/
    for dir in 2D/fonts fonts; do
        url="$NOTO_EMOJI_BASE_URL""/""$dir""/""$1"
        if download "$url" "$tmpdir""/""$1" 2>/dev/null; then
            echo "downloaded: ""$url"
            return 0
        fi
    done
    echo "ERROR: could not download ""$1"" from ""$NOTO_EMOJI_BASE_URL"
    exit 1
}

echo "=== current fonts ==="
"$PYTHON" "$tool" info "$fontdir"/*.ttf

echo
echo "=== downloading ==="
download_emoji_font NotoColorEmoji.ttf
download_emoji_font Noto-COLRv1.ttf
"$PYTHON" "$tool" check "$tmpdir""/NotoColorEmoji.ttf" --require CBDT --require CBLC
"$PYTHON" "$tool" check "$tmpdir""/Noto-COLRv1.ttf" --require COLR --require CPAL

echo
echo "=== removing normal chars from Noto-COLRv1.ttf (takes about a minute) ==="
# shellcheck disable=SC2086
"$PYTHON" "$tool" strip-emoji $strip_args \
    "$tmpdir""/Noto-COLRv1.ttf" "$tmpdir""/Noto-COLRv1_normal_chars_removed.ttf"

if [ "$with_noto_sans" = "1" ]; then
    echo
    echo "=== Noto Sans ==="
    download "$NOTO_SANS_URL" "$tmpdir""/NotoSans-variable.ttf" || {
        echo "ERROR: could not download ""$NOTO_SANS_URL"
        exit 1
    }
    echo "downloaded: ""$NOTO_SANS_URL"
    "$PYTHON" "$tool" check "$tmpdir""/NotoSans-variable.ttf" --require fvar --require glyf
    "$PYTHON" "$tool" instance "$tmpdir""/NotoSans-variable.ttf" "$tmpdir""/NotoSans-Regular.ttf" --wght 400
    "$PYTHON" "$tool" instance "$tmpdir""/NotoSans-variable.ttf" "$tmpdir""/NotoSans-SemiBold.ttf" --wght 600
fi

# everything worked, now replace the fonts
echo
echo "=== installing ==="
for f in NotoColorEmoji.ttf Noto-COLRv1_normal_chars_removed.ttf NotoSans-Regular.ttf NotoSans-SemiBold.ttf; do
    if [ -f "$tmpdir""/""$f" ]; then
        if cmp -s "$tmpdir""/""$f" "$fontdir""/""$f"; then
            echo "unchanged: ""$f"
        else
            cp "$tmpdir""/""$f" "$fontdir""/""$f"
            echo "updated:   ""$f"
        fi
    fi
done

echo
echo "=== new fonts ==="
"$PYTHON" "$tool" info "$fontdir"/*.ttf
