import sys, zipfile, hashlib
a, b = zipfile.ZipFile(sys.argv[1]), zipfile.ZipFile(sys.argv[2])
h = lambda z: {i.filename: hashlib.sha256(z.read(i.filename)).hexdigest() for i in z.infolist()}
ha, hb = h(a), h(b)
print("entrees G8", len(ha), "nouvel", len(hb))
print("ajoutees", sorted(set(hb) - set(ha))); print("retirees", sorted(set(ha) - set(hb)))
print("modifiees", sorted(k for k in set(ha) & set(hb) if ha[k] != hb[k]))
