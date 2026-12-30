#!/bin/bash
# Dans GitHub Actions : le premier téléphone est déjà démarré, on en ajoute un second.
set -e
cd "$(dirname "$0")/.."
(cd server && npx wrangler dev --port 8797 --var INVITATION:essai-local > /tmp/serveur.log 2>&1 &)
echo no | avdmanager create avd --force -n second -k "system-images;android-34;google_apis;x86_64" -d pixel_6
"$ANDROID_HOME/emulator/emulator" -avd second -port 5556 -no-window -gpu swiftshader_indirect -noaudio -no-boot-anim -camera-back none > /tmp/second.log 2>&1 &
adb -s emulator-5556 wait-for-device
for i in $(seq 90); do [ "$(adb -s emulator-5556 shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 4; done
python3 tests/deux_telephones.py android/app/build/outputs/apk/debug/app-debug.apk /tmp/essai
