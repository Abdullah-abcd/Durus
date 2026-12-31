#!/usr/bin/env python3
"""Compares an APK made with -PavecR8 with the ordinary one: every class found by its NAME while the app runs must still be there.

    python3 scripts/verifie_r8.py ordinaire.apk r8.apk

It proves the classes and their methods are present, not that the app plays a lesson: only a phone does (docs/refonte/VITESSE.md).
"""
import re
import struct
import sys
import zipfile


def uleb(b, p):
    n = shift = 0
    while True:
        c = b[p]; p += 1
        n |= (c & 127) << shift; shift += 7
        if c < 128: return n, p


def classes(apk):
    """{class: (its parent, its interfaces, the names of its methods)}"""
    found = {}
    z = zipfile.ZipFile(apk)
    for name in z.namelist():
        if not re.fullmatch(r"classes\d*\.dex", name): continue
        b = z.read(name)
        u4 = lambda p: struct.unpack_from("<I", b, p)[0]
        u2 = lambda p: struct.unpack_from("<H", b, p)[0]
        strings, types, methods, defs = u4(60), u4(68), u4(92), u4(100)
        def text(i):
            _, p = uleb(b, u4(strings + 4 * i))
            return b[p:b.index(0, p)].decode("utf-8", "replace")
        dotted = lambda i: text(u4(types + 4 * i))[1:-1].replace("/", ".")
        for k in range(u4(96)):
            d = defs + 32 * k
            parent, faces, data = u4(d + 8), u4(d + 12), u4(d + 24)
            own = set()
            if data:
                (nsf, p), sizes = uleb(b, data), []
                for _ in range(3): n, p = uleb(b, p); sizes.append(n)
                for _ in range(2 * (nsf + sizes[0])): _, p = uleb(b, p)
                for count in sizes[1:]:
                    m = 0
                    for _ in range(count):
                        n, p = uleb(b, p); m += n
                        _, p = uleb(b, p); _, p = uleb(b, p)
                        own.add(text(u4(methods + 8 * m + 4)))
            found[dotted(u4(d))] = (
                "" if parent == 0xFFFFFFFF else dotted(parent),
                [dotted(u2(faces + 4 + 2 * i)) for i in range(u4(faces))] if faces else [], own)
    return found


def made_by_compiler(name):
    """Lambdas and bridges D8 adds, constants already worked out, that nobody looks for by name; R8 makes its own."""
    return re.search(r"\$\d+$", name) or any(x in name for x in ("$$ExternalSynthetic", "$$InternalSynthetic", "-IA", "lambda$", "$r8$", "-$$", "access$", "$values", "$$Nest", "<clinit>"))


# R8 writes this list straight into the code (kotlinx.coroutines documents it).
WRITTEN_IN_CODE = {"META-INF/services/kotlinx.coroutines.internal.MainDispatcherFactory"}


def main(normal, small):
    a, b = classes(normal), classes(small)
    a = {c: (p, i, {m for m in own if not made_by_compiler(m)}) for c, (p, i, own) in a.items() if not made_by_compiler(c)}
    z = zipfile.ZipFile(small)

    def below(cls, top):
        while cls in a:
            if cls == top: return True
            cls = a[cls][0]
        return cls == top

    services = {}
    for n in z.namelist():
        if n.startswith("META-INF/services/"):
            services[n[18:]] = [l.split("#")[0].strip() for l in z.read(n).decode().splitlines() if l.split("#")[0].strip()]
    lost_services = [n for n in zipfile.ZipFile(normal).namelist() if n.startswith("META-INF/services/") and n not in z.namelist() and n not in WRITTEN_IN_CODE]
    manifest = z.read("AndroidManifest.xml")
    manifest = manifest.decode("utf-16-le", "replace") + manifest[1:].decode("utf-16-le", "replace") + manifest.decode("utf-8", "replace")

    groups = {
        "manifest": [c for c in a if re.search(re.escape(c) + r"(?![\w$.])", manifest) and "." in c],
        "workers": [c for c in a if c.startswith("com.durus.") and below(c, "androidx.work.ListenableWorker")],
        "Room": [c for c in a if c.endswith("_Impl") and below(c, "androidx.room.RoomDatabase")],
        "services": [c for l in services.values() for c in l if c in a],
        "Rhino": [c for c in a if c.startswith("org.mozilla.javascript.")],
        "timeago": [c for c in a if c.startswith("org.schabi.newpipe.extractor.timeago.")],
        "erreurs NewPipe": [c for c in a if below(c, "org.schabi.newpipe.extractor.exceptions.ExtractionException")],
        "composants de démarrage": [c for c in a if "androidx.startup.Initializer" in a[c][1]],
    }
    bad = 0
    for name, wanted in groups.items():
        gone = [c for c in wanted if c not in b]
        thin = [c for c in wanted if c in b and name in ("Rhino", "timeago", "erreurs NewPipe") and a[c][2] - b[c][2]]
        nothing_there = not wanted
        bad += len(gone) + len(thin) + nothing_there
        print(f"{'KO' if gone or thin or nothing_there else 'ok'}  {name}: {len(wanted) - len(gone)}/{len(wanted)}" + "".join(f"\n      absente : {c}" for c in gone[:15]) + "".join(f"\n      méthodes perdues : {c}" for c in thin[:15]))
    # A serializer nobody asks for may go, with its class; a class that stays with its Companion must keep both.
    ser = [c for c in a if c.startswith("com.durus.") and c.endswith("$$serializer")]
    kept = [c for c in ser if c in b]
    half = [c for c in ser if c not in b and c[:-13] in b]
    print(f"{'ok' if kept else 'KO'}  sérialiseurs: {len(kept)}/{len(ser)}" + "".join(f"\n      à regarder : {c}" for c in half))
    for s in lost_services: print("      liste de services absente :", s)
    bad += len(lost_services) + (not kept)
    print("Tout est là." if not bad else f"{bad} problème(s).")
    return 1 if bad else 0


if __name__ == "__main__":
    if len(sys.argv) != 3: sys.exit(__doc__)
    sys.exit(main(*sys.argv[1:]))
