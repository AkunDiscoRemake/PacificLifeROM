#!/usr/bin/env python3
"""Read-only: which Hermes strings in the Home bundle are (or contain) network endpoints?
usage: find-endpoints.py <disasm_dir>"""
import json, sys
strings = json.load(open(sys.argv[1] + "/string.json"))
print("entry example:", {k: (v if not isinstance(v, str) else v[:40]) for k, v in strings[0].items()})
for needle in ("graph.oculus.com", "graph.facebook.com", "/graphql", "graph."):
    print(f"--- strings containing {needle!r}")
    for e in strings:
        v = e.get("value")
        if isinstance(v, str) and needle in v:
            print(f"  id={e['id']:<6} len={len(v):<4} {v[:110]!r}")
