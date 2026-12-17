#!/bin/bash
source /workspace/sentinel-dot/env-build.sh >/dev/null 2>&1
source /workspace/sentinel-dot/mlkit-r8-work/run-lib.sh
BT=/workspace/sentinel-dot/android-sdk/build-tools/36.0.0
C=/workspace/sentinel-dot/build-g8-mlkit-r8
A=$C/app/build/outputs/apk/commercialPreview/app-commercialPreview-unsigned.apk
AAB=$C/app/build/outputs/bundle/commercialPreview/app-commercialPreview.aab
G=/workspace/sentinel-dot/build-g8/binaires/app-commercialPreview-unsigned.apk
R=/workspace/sentinel-dot/build-g8/source
run M00-arbre-overlay-labo-attendu "cd $R && export GIT_INDEX_FILE=/tmp/idx-mlkit-\$\$ && git read-tree c0b577f94631996b2f9160c00b9b7c6989751644 && git apply --cached $W/kit/Sentinel-G8-MLKit-R8.patch && echo attendu=\$(git write-tree) && echo obtenu=\$(head -1 $W/journaux/B02-arbre-overlay-labo.txt) && rm -f \$GIT_INDEX_FILE"
run M01-sha256-sorties "sha256sum $A $AAB $G; ls -l $A $AAB"
run M02-identite-badging "$BT/aapt2 dump badging $A | grep -E '^package|sdkVersion|targetSdk|native-code'"
run M03-manifeste-complet "$BT/aapt2 dump xmltree --file AndroidManifest.xml $A"
run M04-permissions-vs-G8 "diff <($BT/aapt2 dump permissions $G) <($BT/aapt2 dump permissions $A) && echo PERMISSIONS_IDENTIQUES_G8; $BT/aapt2 dump permissions $A"
run M05-vpn-wireguard "$BT/aapt2 dump xmltree --file AndroidManifest.xml $A | grep -ci 'BIND_VPN_SERVICE\|VpnService\|wireguard'; unzip -l $A | grep -ci wireguard; for d in \$(unzip -Z1 $A | grep -E 'classes[0-9]*.dex'); do unzip -p $A \$d > /tmp/mlk.dex; $BT/dexdump /tmp/mlk.dex | grep -c 'Lcom/wireguard' ; done; rm -f /tmp/mlk.dex; echo fin"
run M06-manifeste-diff-vs-G8 "diff <($BT/aapt2 dump xmltree --file AndroidManifest.xml $G) <($BT/aapt2 dump xmltree --file AndroidManifest.xml $A) && echo MANIFESTE_IDENTIQUE_G8"
run M07-zipalign-16k "$BT/zipalign -c -P 16 -v 4 $A | tail -5"
run M08-elf-16k "python3 /workspace/sentinel-dot/mlkit-r8-work/elf16k.py $A"
run M09-contenu-vs-G8 "python3 /workspace/sentinel-dot/mlkit-r8-work/zipdiff.py $G $A"
