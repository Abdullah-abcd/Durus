#!/bin/bash
# Dans GitHub Actions : le premier téléphone est déjà démarré, on en ajoute un second.
set -e
cd "$(dirname "$0")/.."
# Tout ce que ce script démarre est arrêté à la sortie, sinon l'étape ne se termine jamais.
trap 'adb -s emulator-5556 emu kill >/dev/null 2>&1; pkill -f "avd second" ; pkill -f "wrangler dev"; pkill -f workerd; pkill -x turnserver; true' EXIT
echo no | avdmanager create avd --force -n second -k "system-images;android-34;google_apis;x86_64" -d pixel_6
"$ANDROID_HOME/emulator/emulator" -avd second -port 5556 -no-window -gpu swiftshader_indirect -noaudio -no-boot-anim -camera-back none > /tmp/second.log 2>&1 &
adb -s emulator-5556 wait-for-device
for i in $(seq 90); do [ "$(adb -s emulator-5556 shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 4; done
# Deux téléphones sur une petite machine : on masque les fenêtres « ne répond pas » du système (les plantages restent lus).
for t in emulator-5554 emulator-5556; do adb -s $t shell settings put global hide_error_dialogs 1; done
sleep 30
rm -rf server/.wrangler/state  # les comptes des tests précédents ne restent pas
(cd server && npx wrangler dev --port 8797 > /tmp/serveur.log 2>&1 &)
turnserver -n --listening-port 3478 --lt-cred-mech --user essai:essai --realm essai --no-tls --no-dtls --no-cli > /tmp/relais.log 2>&1 &
sleep 10
python3 tests/deux_telephones.py android/app/build/outputs/apk/debug/app-debug.apk /tmp/essai
