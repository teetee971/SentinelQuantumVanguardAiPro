W=/workspace/sentinel-dot/mlkit-r8-work
mkdir -p $W/journaux
run() { local id="$1"; shift; local out="$W/journaux/$id.txt"; ( eval "$*" ) > "$out" 2>&1; local rc=$?; printf '%s\t%s\t%s\tjournaux/%s.txt\t%s\n' "$id" "$rc" "$(date -u '+%Y-%m-%dT%H:%M:%SZ')" "$id" "$*" >> $W/commandes.tsv; echo "$id rc=$rc"; }
