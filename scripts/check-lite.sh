#!/usr/bin/env bash
set -euo pipefail
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
version=$(awk -F '"' '/^ *versionName = / {print $2; exit}' lite/build.gradle.kts)
test -n "$version"
cd "$(mktemp -d)"
url="https://raw.githubusercontent.com/${GITHUB_REPOSITORY:-asanthoshachari50-sys/ember}/downloads"
file="Ember-Lite-$version.apk"
curl -fsSL --retry 4 --retry-all-errors -o "$file" "$url/$file"
curl -fsSL --retry 4 --retry-all-errors "$url/SHA256SUMS.txt?lite=$version" |
    awk -v name="$file" '$2 == name {print}' | sha256sum --check
adb install -r "$file"
adb shell am start -W -n dev.srinivasachari.ember.lite/dev.ember.lite.MainActivity
sleep 4
adb shell pidof dev.srinivasachari.ember.lite
adb shell dumpsys package dev.srinivasachari.ember.lite | grep -F "versionName=$version"
adb shell uiautomator dump /sdcard/lite.xml
adb exec-out cat /sdcard/lite.xml > screen.xml
grep -q 'Where to?' screen.xml
grep -q 'WhatsApp' screen.xml
echo "Ember Lite home screen visible on API $(adb shell getprop ro.build.version.sdk)"
