#!/bin/bash
source /workspace/sentinel-dot/env-build.sh
W=/workspace/sentinel-dot/mlkit-r8-work
C=/workspace/sentinel-dot/build-g8-mlkit-r8
T=":app:testDebugUnitTest :wear-app:testDebugUnitTest :wearable-contract:test :wearable-security:test"
cd $C
date -u +%FT%TZ > $W/journaux/B01-horodatage.txt
gradle --offline --rerun-tasks --no-build-cache $PROPS $T :app:assembleCommercialPreview :app:bundleCommercialPreview :app:lintCommercialPreview > $W/journaux/B01-gradle-build-produit.log 2>&1
echo $? > $W/journaux/B01-rc.txt
date -u +%FT%TZ >> $W/journaux/B01-horodatage.txt
mkdir -p $W/xml-produit
for m in app wear-app; do mkdir -p $W/xml-produit/$m; cp $m/build/test-results/testDebugUnitTest/TEST-*.xml $W/xml-produit/$m/ 2>/dev/null; done
for m in wearable-contract wearable-security; do mkdir -p $W/xml-produit/$m; cp $m/build/test-results/test/TEST-*.xml $W/xml-produit/$m/ 2>/dev/null; done
# overlay labo : arbre patché + 21 fichiers labo identiques à G7/G8
L=/workspace/sentinel-dot/build-g8-mlkit-r8-labo
rm -rf $L && mkdir -p $L && cd $C && git archive --format=tar HEAD | tar -x -C $L
R=/workspace/sentinel-dot/build-g8/source
cd $R && git archive --format=tar eafa136 app/src/test/java/com/sentinel/quantum/data/MigrationV29BackupLabTest.kt app/src/test/resources/migration-v29 | tar -x -C $L
cd $L && git init -q && git add -A -f && git write-tree > $W/journaux/B02-arbre-overlay-labo.txt && git ls-files | wc -l >> $W/journaux/B02-arbre-overlay-labo.txt
date -u +%FT%TZ > $W/journaux/B02-horodatage.txt
gradle --offline --rerun-tasks --no-build-cache $PROPS $T > $W/journaux/B02-gradle-tests-labo.log 2>&1
echo $? > $W/journaux/B02-rc.txt
date -u +%FT%TZ >> $W/journaux/B02-horodatage.txt
mkdir -p $W/xml-labo
for m in app wear-app; do mkdir -p $W/xml-labo/$m; cp $m/build/test-results/testDebugUnitTest/TEST-*.xml $W/xml-labo/$m/ 2>/dev/null; done
for m in wearable-contract wearable-security; do mkdir -p $W/xml-labo/$m; cp $m/build/test-results/test/TEST-*.xml $W/xml-labo/$m/ 2>/dev/null; done
echo fini > $W/build-fini.txt
