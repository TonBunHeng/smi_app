#!/usr/bin/env bash
# Builds the app, installs it on the running emulator or phone, and opens it.
#   ./run.sh                                  the app uses localhost:8000, forwarded to this computer (emulator or USB phone)
#   ./run.sh http://192.168.1.20:8000/api/    another server, e.g. your computer's Wi-Fi address for a phone without USB
set -euo pipefail
cd "$(dirname "$0")"

if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
[ -x "$JAVA_HOME/bin/java" ] || { echo "Java not found. Install Android Studio, or set JAVA_HOME to a JDK 17 or newer."; exit 1; }

ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
[ -x "$ADB" ] || { echo "adb not found at $ADB. Install the Android SDK platform-tools from Android Studio."; exit 1; }
DEVICES=$("$ADB" devices | awk 'NR>1 && $2=="device" {print $1}')
[ -n "$DEVICES" ] || { echo "No emulator or phone connected. Start one in Android Studio (Device Manager), then run this again."; exit 1; }

SERVER="${1:-http://localhost:8000/api/}"
echo "Server: $SERVER"
case "$SERVER" in
  *localhost:8000*) curl -s -o /dev/null --max-time 3 http://127.0.0.1:8000/ || echo "Warning: nothing answers on port 8000. Start the backend: cd ~/Desktop/smi_system && php artisan serve";;
esac

./gradlew -q assembleDebug "-Piis.baseUrl=$SERVER"
for d in $DEVICES; do
  # The device's localhost:8000 reaches this computer's port 8000.
  case "$SERVER" in *localhost:8000*) "$ADB" -s "$d" reverse tcp:8000 tcp:8000 >/dev/null;; esac
  "$ADB" -s "$d" install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null
  "$ADB" -s "$d" shell am start -n com.smartintern.student/.MainActivity >/dev/null
  echo "Started on $d"
done
