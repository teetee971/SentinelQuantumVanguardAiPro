#!/bin/bash
source /workspace/sentinel-dot/env-build.sh >/dev/null 2>&1
source /workspace/sentinel-dot/mlkit-r8-work/run-lib.sh
BT=/workspace/sentinel-dot/android-sdk/build-tools/36.0.0
A=/workspace/sentinel-dot/build-g8-mlkit-r8/app/build/outputs/apk/commercialPreview/app-commercialPreview-unsigned.apk
S=$W/signe; mkdir -p $S
K=$(mktemp -d /tmp/qa-jetable-XXXXXX); echo $K > $W/.chemin-cle-temporaire
P=$(head -c 24 /dev/urandom | base64 | tr -dc A-Za-z0-9)
export KP="$P"
run S01-keytool-cle-jetable "$JAVA_HOME/bin/keytool -genkeypair -keystore $K/qa.p12 -storetype PKCS12 -alias qa -keyalg RSA -keysize 3072 -validity 30 -storepass:env KP -dname 'CN=Sentinel QA jetable G8 MLKit, OU=Laboratoire fictif, O=Test uniquement, C=FR' && echo cle_creee_hors_depot"
run S02-zipalign-app "$BT/zipalign -f -P 16 4 $A $S/APP-aligne.apk && $BT/zipalign -c -P 16 4 $S/APP-aligne.apk && echo ALIGNE_OK"
run S03-apksigner-app "$BT/apksigner sign --ks $K/qa.p12 --ks-key-alias qa --ks-pass env:KP --out $S/APP.apk $S/APP-aligne.apk && echo SIGNE"
run S04-apksigner-verify-app "$BT/apksigner verify -v --print-certs $S/APP.apk && sha256sum $S/APP.apk"
APPSHA=$(sha256sum $S/APP.apk | cut -d' ' -f1)
CERT=$($BT/apksigner verify --print-certs $S/APP.apk | awk -F': ' '/certificate SHA-256 digest/{print $2; exit}')
echo "$APPSHA $CERT" > $W/identite-nouvelle.txt
# V3 mise à jour : copie git pour diff
V=$W/v3-maj; rm -rf $V; cp -r $W/v3 $V; cd $V && git init -q && git add -A && git -c user.name='Grok Bot' -c user.email=grok-bot@localhost commit -qm 'V3 source telle que recue'
printf '%s %s\n' "$APPSHA" "$CERT" > $V/test/assets/identite.txt
run S05-v3-diff "cd $V && git diff --stat && git diff"
cd $V && git diff > $W/v3-identite.diff
TB=$W/test-build; rm -rf $TB; mkdir -p $TB; cp -r $V/test/. $TB/
J=/workspace/sentinel-dot/android-sdk/platforms/android-37.0/android.jar
run S06-build-test "cd $TB && mkdir -p classes dex && $JAVA_HOME/bin/javac --release 8 -encoding UTF-8 -cp $J -d classes code/*.java && $JAVA_HOME/bin/jar cf classes.jar -C classes . && $BT/d8 --release --min-api 36 --lib $J --output dex classes.jar && $BT/aapt2 link -I $J --manifest AndroidManifest.xml -A assets -0 png -o shell.apk && cp shell.apk unsigned.apk && python3 -c \"import zipfile; z=zipfile.ZipFile('unsigned.apk','a'); z.write('dex/classes.dex','classes.dex'); z.close()\" && $BT/zipalign -f -P 16 4 unsigned.apk aligned.apk && echo TEST_NON_SIGNE_OK"
run S07-apksigner-test "$BT/apksigner sign --ks $K/qa.p12 --ks-key-alias qa --ks-pass env:KP --out $S/TEST.apk $TB/aligned.apk && $BT/apksigner verify -v --print-certs $S/TEST.apk && sha256sum $S/TEST.apk"
run S08-meme-certificat "a=\$($BT/apksigner verify --print-certs $S/APP.apk | grep 'certificate SHA-256'); b=\$($BT/apksigner verify --print-certs $S/TEST.apk | grep 'certificate SHA-256'); echo \"APP  \$a\"; echo \"TEST \$b\"; [ \"\$a\" = \"\$b\" ] && echo MEME_CERTIFICAT=OUI"
run S09-empreintes-dans-test "echo attendu=\$(cat $W/identite-nouvelle.txt); echo embarque=\$(unzip -p $S/TEST.apk assets/identite.txt); [ \"\$(unzip -p $S/TEST.apk assets/identite.txt | tr -s ' \n' ' ' | sed 's/ \$//')\" = \"\$(cat $W/identite-nouvelle.txt)\" ] && echo EMPREINTES_OK; unzip -p $S/TEST.apk assets/fixture.png | sha256sum; $BT/aapt2 dump badging $S/TEST.apk | head -3; $BT/aapt2 dump xmltree --file AndroidManifest.xml $S/TEST.apk | grep -E 'targetPackage|instrumentation|name'"
run S10-verifier-mlkit-app-signe "python3 $W/kit/Verifier-MLKit-APK.py $S/APP.apk $BT/dexdump && python3 $W/verifier_alignement_16k.py $S/APP.apk | tail -2 && $BT/aapt2 dump badging $S/APP.apk | head -1"
run S11-suppression-cle "rm -rf $K && test ! -e $K && echo CLE_JETABLE_SUPPRIMEE && rm -f $W/.chemin-cle-temporaire"
unset KP P
