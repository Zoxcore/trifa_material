#! /bin/bash

_HOME2_=$(dirname $0)
export _HOME2_
_HOME_=$(cd $_HOME2_;pwd)
export _HOME_

basedir="$_HOME_""/../"

cd "$basedir"

if [[ $(git status --porcelain --untracked-files=no) ]]; then
	echo "ERROR: git repo has changes."
	echo "please commit or cleanup the git repo."
	exit 1
else
	echo "git repo clean."
fi


./tools/check_release_jni_libs.sh
res_1=$?
if [ $res_1 -ne 0 ]; then
	echo "ERROR: JNI libs have some problem."
	exit 1
else
	echo "JNI lib are ok."
fi

f1="build.gradle.kts"
f2="asan_run.sh"

cur_m_version=$(cat "$f1" | grep 'version = "' | head -1 | \
	sed -e 's#^.*version = "##' | \
	sed -e 's#"$##')

echo "$cur_m_version"

# only the last number is increased: 1.0.9 -> 1.0.10, 1.0.99 -> 1.0.100
# the numbers before it are never changed here, only a human does that (in build.gradle.kts)
if ! [[ "$cur_m_version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
	echo "ERROR: version must look like 1.2.3 but it is: ""$cur_m_version"
	exit 1
fi
upper_version_numbers="${cur_m_version%.*}"
last_version_number="${cur_m_version##*.}"
# "10#" reads the number as decimal, also if it starts with 0
next_m_version="$upper_version_numbers"".""$[ 10#$last_version_number + 1 ]"

echo "$next_m_version"


sed -i -e 's#version = ".*#version = "'"$next_m_version"'"#' "$f1"
sed -i -e 's#trifa_material-linux-x64-'"$cur_m_version"'.jar#trifa_material-linux-x64-'"$next_m_version"'.jar#' "$f2"


commit_message="new version ""$next_m_version"
tag_name='v'"$next_m_version"

git commit -m "$commit_message" "$f1" "$f2"
git tag -a "$tag_name" -m "$tag_name"
