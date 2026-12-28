#!/usr/bin/env bash
# Builds « Durus essai » (app/src/apercu) with its own catalogue. Publishes nothing and writes nothing on GitHub.
#   scripts/apercu.sh <private folder for the throwaway key> <work folder> [repo for the trial app]
# The work folder keeps what was read from YouTube: a second build is much quicker.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
private=$(mkdir -p "$1" && cd "$1" && pwd)
work=$(mkdir -p "$2" && cd "$2" && pwd)
repo=${3:-Abdullah-abcd/Durus}
# Later builds must be newer (Android update) and at least the catalogue's MIN_APP.
code=$(date -u +%y%m%d%H)

if [ ! -f "$private/essai.keystore" ]; then
  umask 077
  head -c 24 /dev/urandom | base64 | tr -d '/+=' > "$private/essai.motdepasse"
  keytool -genkeypair -keystore "$private/essai.keystore" -storetype PKCS12 -alias essai -keyalg RSA -keysize 2048 -validity 3650 \
    -dname "CN=Durus essai" -storepass:file "$private/essai.motdepasse"
fi
export APERCU_KEYSTORE="$private/essai.keystore"
APERCU_PASSWORD=$(cat "$private/essai.motdepasse"); export APERCU_PASSWORD

python3 -m venv "$work/venv"
"$work/venv/bin/pip" install -q -r catalog/requirements.txt
gradle -q :core:installDist
catalogue() { (cd "$root/catalog" && DURUS_KEY_PASSWORD="$APERCU_PASSWORD" "$work/venv/bin/python" -m durus_catalog "$@"); }
folders=(--state "$work/state" --staging "$work/staging" --published "$work/published" --certificate "$work/essai.pem" --keystore "$APERCU_KEYSTORE")
catalogue collect --state "$work/state" --images "${IMAGES:-0}" --minutes "${MINUTES:-90}"
rm -rf "$work/published"
catalogue build "${folders[@]}"
catalogue sign "${folders[@]}"
# A zip: Android's build would unpack loose .gz files of the assets and rename them.
mkdir -p "$work/assets" && rm -f "$work/assets/catalogue.zip"
(cd "$work/staging" && zip -q -r -0 "$work/assets/catalogue.zip" manifest.json manifest.sig $(ls | grep -v '^manifest\.'))

gradle -q :app:assembleApercu -PghRepo="$repo" -PversionCode="$code" -PapercuAssets="$work/assets"
ls -l app/build/outputs/apk/apercu/*.apk
