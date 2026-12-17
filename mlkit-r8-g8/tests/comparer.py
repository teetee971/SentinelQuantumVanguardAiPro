#!/usr/bin/env python3
import json, glob, xml.etree.ElementTree as ET
W = "/workspace/sentinel-dot/mlkit-r8-work"
ref = json.load(open("/workspace/sentinel-dot/tests-g8-work/test-ids-g8.json"))
ref_prod = {tuple(r[:3]): r[3] for r in ref["produit"]}
ref_lab = {tuple(r[:3]): r[3] for r in ref["labo"]}
MODS = ["app", "wear-app", "wearable-contract", "wearable-security"]
LAB = "MigrationV29BackupLabTest"
def load(root):
    out, dup = {}, []
    for m in MODS:
        for f in sorted(glob.glob(root + "/" + m + "/TEST-*.xml")):
            for c in ET.parse(f).getroot().iter("testcase"):
                st = "passed"
                if c.find("failure") is not None: st = "failed"
                elif c.find("error") is not None: st = "error"
                elif c.find("skipped") is not None: st = "skipped"
                k = (m, c.get("classname"), c.get("name"))
                if k in out: dup.append(k)
                out[k] = st
    return out, dup
def cnt(d, s): return sum(1 for v in d.values() if v == s)
prod, dp = load(W + "/xml-produit")
laball, dl = load(W + "/xml-labo")
lab = {k: v for k, v in laball.items() if k[1].endswith(LAB)}
labprod = {k: v for k, v in laball.items() if not k[1].endswith(LAB)}
print("BASE G8 : produit", len(ref_prod), "+ labo", len(ref_lab))
print("module | G8 produit | NOUVEAU produit | ajoutes | absents | ignores | echecs | erreurs | passes")
tot = [0]*8
for m in MODS:
    r = {k: v for k, v in ref_prod.items() if k[0] == m}
    g = {k: v for k, v in prod.items() if k[0] == m}
    row = [len(r), len(g), len(set(g)-set(r)), len(set(r)-set(g)), cnt(g,"skipped"), cnt(g,"failed"), cnt(g,"error"), cnt(g,"passed")]
    tot = [a+b for a, b in zip(tot, row)]
    print(" | ".join(map(str, [m] + row)))
print(" | ".join(map(str, ["TOTAL"] + tot)))
print("doublons produit", len(dp), "doublons passe labo", len(dl))
print("AJOUTES produit:", sorted(set(prod)-set(ref_prod)))
print("ABSENTS produit:", sorted(set(ref_prod)-set(prod)))
ch = [(k, ref_prod[k], prod[k]) for k in sorted(set(prod) & set(ref_prod)) if prod[k] != ref_prod[k]]
print("STATUTS CHANGES produit:", ch)
print()
print("LABO : G8", len(ref_lab), "| NOUVEAU", len(lab), "| ajoutes", len(set(lab)-set(ref_lab)), "| absents", len(set(ref_lab)-set(lab)), "| ignores", cnt(lab,"skipped"), "| echecs", cnt(lab,"failed"), "| erreurs", cnt(lab,"error"), "| passes", cnt(lab,"passed"))
chl = [(k, ref_lab[k], lab[k]) for k in sorted(set(lab) & set(ref_lab)) if lab[k] != ref_lab[k]]
print("STATUTS CHANGES labo:", chl)
print("Passe labo, tests produit :", len(labprod), "| ecart vs passe produit :", len(set(labprod) ^ set(prod)), "| statuts differents :", sum(1 for k in set(labprod) & set(prod) if labprod[k] != prod[k]))
ok = (set(prod) == set(ref_prod) and set(lab) == set(ref_lab) and not ch and not chl and not dp and not dl
      and cnt(prod,"failed")+cnt(prod,"error") == 0 and cnt(lab,"failed")+cnt(lab,"error") == 0)
print("COMPARAISON_G8=" + ("IDENTIQUE" if ok else "ECART"))
json.dump({"produit": sorted([list(k)+[v] for k, v in prod.items()]), "labo": sorted([list(k)+[v] for k, v in lab.items()])}, open(W + "/test-ids-mlkit-r8.json", "w"), indent=0)
