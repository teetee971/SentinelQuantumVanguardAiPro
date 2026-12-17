#!/bin/bash
source /workspace/sentinel-dot/mlkit-r8-work/run-lib.sh
R=/workspace/sentinel-dot/build-g8/source
C=/workspace/sentinel-dot/build-g8-mlkit-r8
run E01-sha256-entrees "cd $W/entrees && sha256sum Sentinel-G8-correctif-MLKit-R8.zip Sentinel-G8-Firebase-V3-sources.zip && test \$(sha256sum Sentinel-G8-correctif-MLKit-R8.zip | cut -d' ' -f1) = 70a5e9c4ba5ee9e16c9d8cc23a5e50a1517d2d0a18fca21d9620841b4da56e64 && echo KIT_SHA256=OK"
run E02-kit-sha256sums-internes "cd $W/kit && sha256sum -c SHA256SUMS"
run E03-reference-inchangee "cd $R && echo HEAD=\$(git rev-parse HEAD) && git status --porcelain --untracked-files=no | wc -l"
run E04-copie-isolee "rm -rf $C && mkdir -p $C && cd $R && git archive --format=tar 72b1bb45f290dd9edf605dd3aaefab9d7f7dc3a1 | tar -x -C $C && cd $C && git init -q && git add -A -f && echo arbre_copie=\$(git write-tree) && echo fichiers=\$(git ls-files | wc -l) && git -c user.name='Grok Bot' -c user.email=grok-bot@localhost commit -qm 'G8 exact 72b1bb45 (base)' && echo commit_base=\$(git rev-parse HEAD) && test \$(git rev-parse HEAD^{tree}) = 72b1bb45f290dd9edf605dd3aaefab9d7f7dc3a1 && test \$(git ls-files | wc -l) -eq 1071"
run E05-patch-check "cd $C && git apply --check -v $W/kit/Sentinel-G8-MLKit-R8.patch"
run E06-patch-apply "cd $C && git apply -v $W/kit/Sentinel-G8-MLKit-R8.patch && git diff --stat && git diff > $W/patch-r8-applique.diff && git -c user.name='Grok Bot' -c user.email=grok-bot@localhost commit -qam 'ML Kit : keep des 4 constructeurs sans argument (patch R8 du kit)' && echo commit_patch=\$(git rev-parse HEAD) && echo arbre_apres_patch=\$(git rev-parse HEAD^{tree}) && echo fichiers=\$(git ls-files | wc -l) && git diff --name-status HEAD~1 HEAD"
run E07-r8-actif "cd $C && grep -n 'minifyEnabled\|proguardFiles\|commercialPreview {' app/build.gradle | head; grep -n 'dontobfuscate\|dontshrink\|dontoptimize' app/proguard-rules.pro; echo fin"
