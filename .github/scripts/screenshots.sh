#!/usr/bin/env bash
source "$(dirname "$0")/lib.sh"

# The emulator has no HMS Core. The app starts and explains what is missing.
adb shell pm grant "$PKG" android.permission.POST_NOTIFICATIONS
launch
shot start "Push token"
tap "REFRESH TOKEN"
shot refresh "agconnect-services.json is missing"
