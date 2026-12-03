#!/usr/bin/env python3
"""Read-only: which hash of which key string gives the observed file names in the Home's files/asynclocal/ ?
Observed (device): 0d1079bf4610ea55bfbb7918b16f46a2, 2d80026a18bb4c124602a74caa09f94a, 6372bf3a24cae8dc501386efb1661769(.keys)"""
import hashlib, itertools

observed = {"0d1079bf4610ea55bfbb7918b16f46a2", "2d80026a18bb4c124602a74caa09f94a", "6372bf3a24cae8dc501386efb1661769"}
keys = ["reduxPersist:library", "reduxPersist:settings", "keys", ".keys", "__keys__", "asynclocal", "reduxPersist",
        "library", "settings", "VrShellEnvironmentDataCacheKey"]
prefixes = ["", "asynclocal/", "/asynclocal/", "asynclocal:", "RCTAsyncLocalStorage_V1/", "com.oculus.vrshell.home/", "oculus:", "AsyncStorage:"]
suffixes = ["", "\x00", "\n", ".json", ".keys"]
algos = {"md5": lambda b: hashlib.md5(b).hexdigest(), "sha1": lambda b: hashlib.sha1(b).hexdigest()[:32],
         "sha256": lambda b: hashlib.sha256(b).hexdigest()[:32], "md5_16le": None}
encs = {"utf8": lambda s: s.encode("utf-8"), "utf16le": lambda s: s.encode("utf-16-le"), "utf16be": lambda s: s.encode("utf-16-be")}
found = []
for k, p, s, (an, af), (en, ef) in itertools.product(keys, prefixes, suffixes, algos.items(), encs.items()):
    if af is None:
        continue
    cand = p + k + s
    h = af(ef(cand))
    if h in observed:
        found.append((h, an, en, repr(cand)))
    # double-hash and reversed variants
    h2 = af(h.encode())
    if h2 in observed:
        found.append((h2, an + "(hex of " + an + ")", en, repr(cand)))
print("matches:", found if found else "NONE with these variants")
