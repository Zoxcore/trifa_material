#! /bin/sh
#
# run tools/update_noto_fonts.sh inside a docker container,
# so that nothing (python, fonttools, ...) needs to be installed on this computer.
#
# usage (same options as update_noto_fonts.sh):
#   tools/update_noto_fonts_docker.sh [--with-noto-sans] [--keep-space]
#
# optional environment variables:
#   DOCKER             docker command (default: docker), e.g. DOCKER=podman
#   DOCKER_IMAGE       default: python:3.12-slim
#   FONTTOOLS_VERSION  pin fonttools, e.g. FONTTOOLS_VERSION=4.67.0 (default: latest)
#   NOTO_EMOJI_REF, NOTO_EMOJI_BASE_URL, NOTO_SANS_URL   see update_noto_fonts.sh

set -e

_HOME2_=$(dirname "$0")
_HOME_=$(cd "$_HOME2_";pwd)
basedir=$(cd "$_HOME_""/../";pwd)

DOCKER="${DOCKER:-docker}"
DOCKER_IMAGE="${DOCKER_IMAGE:-python:3.12-slim}"

fonttools_pkg="fonttools"
if [ "$FONTTOOLS_VERSION""x" != "x" ]; then
    fonttools_pkg="fonttools==""$FONTTOOLS_VERSION"
fi

command -v "$DOCKER" >/dev/null 2>&1 || {
    echo "ERROR: ""$DOCKER"" not found"
    exit 1
}

# only tools/ (read only) and the fonts directory are visible inside the container.
# the container runs as the current user, so the updated fonts are not owned by root.
"$DOCKER" run --rm \
    --user "$(id -u)":"$(id -g)" \
    -e HOME=/tmp \
    -e PYTHONPATH=/tmp/pydeps \
    -e PIP_DISABLE_PIP_VERSION_CHECK=1 \
    -e FONTTOOLS_PKG="$fonttools_pkg" \
    -e NOTO_EMOJI_REF \
    -e NOTO_EMOJI_BASE_URL \
    -e NOTO_SANS_URL \
    -v "$_HOME_":/work/tools:ro \
    -v "$basedir""/src/main/resources/fonts":/work/src/main/resources/fonts \
    -w /work \
    "$DOCKER_IMAGE" \
    sh -c 'pip install --quiet --no-cache-dir --target /tmp/pydeps "$FONTTOOLS_PKG" && exec sh tools/update_noto_fonts.sh "$@"' update_noto_fonts "$@"
