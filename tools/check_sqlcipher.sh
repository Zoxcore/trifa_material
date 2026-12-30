#! /bin/bash

# checks if there is a new version of "pkgs_zoffcc_sqlite-jdbc-sqlcipher",
# and updates the version in build.gradle.kts and the checksum in witness.gradle
#
# it changes nothing if jitpack has not published the new version yet.
# jitpack needs some time for that, then just run this script again later

_HOME2_=$(dirname "$0")
export _HOME2_
_HOME_=$(cd "$_HOME2_" && pwd)
export _HOME_

basedir="$_HOME_""/.."
cd "$basedir" || exit 1

name='pkgs_zoffcc_sqlite-jdbc-sqlcipher'
r1='https://github.com/zoff99/'"$name"
u1='https://jitpack.io/com/github/zoff99/'"$name"
f1='build.gradle.kts'
f2='witness.gradle'

# only use tags that look like "1.0.24"
ver=$(timeout 60 git ls-remote --refs --sort='v:refname' --tags "$r1" 2>/dev/null \
    | cut --delimiter='/' --fields=3 \
    | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' \
    | tail -1)

if [ "$ver""x" == "x" ]; then
    echo "ERROR: can not get the newest version from ""$r1"
    exit 1
fi

if grep -F "$name"':'"$ver"'"' "$f1" >/dev/null; then
    echo "version ""$ver"" is already used"
    exit 0
fi

# download the jar file. this also shows if jitpack has published it already
tf=$(mktemp)
trap 'rm -f "$tf"' EXIT

if ! curl --fail --silent --location --max-time 300 "$u1"'/'"$ver"'/'"$name"'-'"$ver"'.jar' -o "$tf"; then
    echo "new version ""$ver"" not yet published on jitpack (or download error)"
    exit 0
fi

# every jar file starts with the letters "PK"
if [ "$(head -c 2 "$tf" | tr -d '\0')" != "PK" ]; then
    echo "ERROR: the download of version ""$ver"" is not a jar file"
    exit 1
fi

checksum=$(sha256sum "$tf" | cut --delimiter=' ' --fields=1)

echo "__VERSIONUPDATE__:""$ver"

sed -i -e 's#'"$name"':[^"]*"#'"$name"':'"$ver"'"#' "$f1"
sed -i -e "s#$name:[^']*'#$name:$ver:$name-$ver.jar:$checksum'#" "$f2"

# make sure that both files were really changed
if ! grep -F "$name"':'"$ver"'"' "$f1" >/dev/null; then
    echo "ERROR: version not updated in ""$f1"
    exit 1
fi

if ! grep -F "$name-$ver.jar:$checksum'" "$f2" >/dev/null; then
    echo "ERROR: checksum not updated in ""$f2"
    exit 1
fi
