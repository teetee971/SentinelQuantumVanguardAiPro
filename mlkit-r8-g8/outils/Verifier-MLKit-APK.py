#!/usr/bin/env python3
"""Check no-arg ML Kit constructors in compiled DEX; no Android runtime test."""
import pathlib
import re
import subprocess
import sys
import tempfile
import zipfile

TARGETS = (
    "com.google.mlkit.common.internal.CommonComponentRegistrar",
    "com.google.mlkit.vision.barcode.internal.BarcodeRegistrar",
    "com.google.mlkit.vision.common.internal.VisionCommonRegistrar",
    "com.google.mlkit.vision.text.internal.TextRegistrar",
)

def main():
    if len(sys.argv) != 3:
        raise SystemExit("Usage : python3 Verifier-MLKit-APK.py APK DEXDUMP")
    matches = {f"L{target.replace('.', '/')};": [] for target in TARGETS}
    with zipfile.ZipFile(sys.argv[1]) as apk, tempfile.TemporaryDirectory() as tmp:
        dex_files = [n for n in apk.namelist() if re.fullmatch(r"classes[0-9]*\.dex", n)]
        if not dex_files or len(set(dex_files)) != len(dex_files):
            raise ValueError("DEX absents ou dupliqués")
        for name in dex_files:
            path = pathlib.Path(tmp) / name
            path.write_bytes(apk.read(name))
            proc = subprocess.run([sys.argv[2], str(path)], check=True,
                                  capture_output=True, text=True, errors="replace")
            for block in re.split(r"(?m)^\s*Class descriptor\s*:\s*'", proc.stdout)[1:]:
                desc, _, body = block.partition("'")
                if desc in matches:
                    direct = body.partition("Direct methods")[2].partition("Virtual methods")[0]
                    matches[desc].append(bool(re.search(
                        r"(?m)^\s*name\s*:\s*'<init>'\s*\n\s*type\s*:\s*'\(\)V'",
                        direct,
                    )))
    ok = True
    for desc, constructors in matches.items():
        status = "PASS" if constructors == [True] else (
            "CLASSE_ABSENTE" if not constructors else (
                "CLASSE_DUPLIQUEE" if len(constructors) > 1 else "CONSTRUCTEUR_ABSENT"))
        print(f"{desc}: {status}")
        ok &= status == "PASS"
    print("MLKIT_DEX=" + ("PASS_STATIQUE" if ok else "FAIL"))
    return 0 if ok else 1

if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError, zipfile.BadZipFile, subprocess.CalledProcessError) as err:
        print(f"MLKIT_DEX=ERREUR ({err})", file=sys.stderr)
        sys.exit(2)
