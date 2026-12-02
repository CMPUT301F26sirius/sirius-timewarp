#!/usr/bin/env bash
set -euo pipefail

if ! command -v adb >/dev/null 2>&1; then
    echo "adb was not found. Install Android SDK Platform-Tools and add adb to PATH." >&2
    exit 1
fi

if ! adb get-state >/dev/null 2>&1; then
    echo "No Android device or emulator is connected. Start the Android Studio emulator first." >&2
    exit 1
fi

for port in 8080 9099 9199; do
    adb reverse "tcp:${port}" "tcp:${port}"
done

echo "ADB reverse forwarding is active for Firestore (8080), Auth (9099), and Storage (9199)."
