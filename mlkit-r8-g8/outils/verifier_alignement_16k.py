#!/usr/bin/env python3
"""Vérifie, sans zipalign, que chaque bibliothèque .so NON COMPRESSÉE d'un APK commence à un
décalage multiple de 16384 (alignement 16 Ko exigé pour Android 15+ / PAGE_SIZE=16384).
Utile dans Termux/proot arm64 où le binaire zipalign x86_64 du SDK ne s'exécute pas.
Usage : python3 verifier_alignement_16k.py fichier.apk
Code de sortie : 0 si toutes les .so stockées sont alignées, 1 sinon, 2 si entrée invalide."""
import struct, sys, zipfile

def main(path):
    try:
        z = zipfile.ZipFile(path)
    except Exception as e:
        print("ENTREE_INVALIDE", e); return 2
    bad = ok = comp = 0
    with open(path, "rb") as f:
        for info in z.infolist():
            if not info.filename.endswith(".so"):
                continue
            if info.compress_type != zipfile.ZIP_STORED:
                comp += 1; print("COMPRESSEE", info.filename); continue
            f.seek(info.header_offset)
            hdr = f.read(30)
            if hdr[:4] != b"PK\x03\x04":
                print("ENTETE_INVALIDE", info.filename); return 2
            n, m = struct.unpack("<HH", hdr[26:30])
            off = info.header_offset + 30 + n + m
            if off % 16384 == 0:
                ok += 1
            else:
                bad += 1; print("NON_ALIGNEE", info.filename, off)
    print("so_stockees_alignees=%d so_non_alignees=%d so_compressees=%d" % (ok, bad, comp))
    return 0 if bad == 0 and comp == 0 else 1

if __name__ == "__main__":
    if len(sys.argv) != 2:
        print(__doc__); sys.exit(2)
    sys.exit(main(sys.argv[1]))
