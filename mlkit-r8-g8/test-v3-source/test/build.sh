#!/usr/bin/env bash
set -euo pipefail
: "${SDK:?Définir SDK sur le dossier Android SDK}"
B="$SDK/build-tools/36.0.0"
J="$SDK/platforms/android-36/android.jar"
mkdir -p classes dex
javac --release 8 -encoding UTF-8 -cp "$J" -d classes code/*.java
jar cf classes.jar -C classes .
"$B/d8" --release --min-api 36 --lib "$J" --output dex classes.jar
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml -A assets -0 png -o shell.apk
cp shell.apk unsigned.apk
(cd dex; zip -q ../unsigned.apk classes.dex)
"$B/zipalign" -f 4 unsigned.apk aligned.apk
echo 'Construction non signée : aligned.apk (outil de test seul)'
