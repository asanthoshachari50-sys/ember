#!/usr/bin/env bash
# This script installs and starts the published builds only on a disposable emulator.
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
version=$(awk -F '"' '/^ *versionName = / {print $2; exit}' app/build.gradle.kts)
test -n "$version"
work=$(mktemp -d)
cd "$work"
url="https://raw.githubusercontent.com/${GITHUB_REPOSITORY:-asanthoshachari50-sys/ember}/downloads"
fetch() {
    curl -fsSL --retry 4 --retry-all-errors --max-time 120 -o "$1" "$url/$1?v=$version"
}
fetch "SHA256SUMS.txt"
install_apk() {
    fetch "$1"
    awk -v name="$1" '$2 == name {print}' SHA256SUMS.txt | sha256sum --check
    adb install -r "$1"
}
open_app() {
    local package="$1"
    adb shell am start -W -n "$package/inc.fun.joyride.MainActivity"
    sleep 4
    adb shell pidof "$package"
    adb shell dumpsys package "$package" > app.txt
    grep -F "versionName=$version" app.txt
    adb shell dumpsys activity activities > screens.txt
    grep -E '(topResumedActivity|mResumedActivity|ResumedActivity).*' screens.txt | grep -F "$package/inc.fun.joyride.MainActivity"
    adb shell am force-stop "$package"
}
abis=$(adb shell getprop ro.product.cpu.abilist)
echo "Device ABIs $abis"
if [[ "$abis" == *arm64-v8a* || "$abis" == *armeabi-v7a* ]]; then
    install_apk Ember-1.3.0.apk
else
    echo 'This emulator has no ARM translation for the older ARM-only APK. Testing a fresh Dev install.'
fi
install_apk "Ember-Dev-$version.apk"
open_app dev.srinivasachari.ember.debug
install_apk "Ember-$version.apk"
open_app dev.srinivasachari.ember
adb shell pm list packages | grep -F 'dev.srinivasachari.ember'
