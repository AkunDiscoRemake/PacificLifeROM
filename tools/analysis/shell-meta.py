#!/usr/bin/env python3
"""Read-only: for every SHELL_MAIN service in the given APKs, print its meta-data keys/values. These keys are how a panel
app describes itself to the shell: if a launch URI or a registration flag appears here, that is how panels are registered.
usage: shell-meta.py <aapt2> <apk> [<apk> ...]"""
import re, subprocess, sys

aapt2, apks = sys.argv[1], sys.argv[2:]
for apk in apks:
    out = subprocess.run([aapt2, "dump", "xmltree", "--file", "AndroidManifest.xml", apk], capture_output=True, text=True).stdout
    lines = out.splitlines()
    pkg = re.search(r'package="([^"]+)"', out)
    print(f"##### {apk.split('/')[-1]}  package={pkg.group(1) if pkg else '?'}")
    i = 0
    while i < len(lines):
        if re.match(r"\s*E: service ", lines[i]):
            indent = len(lines[i]) - len(lines[i].lstrip())
            j = i + 1
            block = []
            while j < len(lines) and (len(lines[j]) - len(lines[j].lstrip()) > indent):
                block.append(lines[j]); j += 1
            text = "\n".join(block)
            if "SHELL_MAIN" in text:
                name = re.search(r'android:name\(0x01010003\)="([^"]+)"', text)
                perm = re.search(r'android:permission\(0x01010006\)="([^"]+)"', text)
                exp = re.search(r'android:exported\(0x01010010\)=(\w+)', text)
                print(f"  service {name.group(1) if name else '?'}  permission={perm.group(1) if perm else '-'}  exported={exp.group(1) if exp else '-'}")
                for m in re.finditer(r'E: meta-data[^\n]*\n\s*A: [^\n]*name\(0x01010003\)="([^"]+)"[^\n]*\n\s*A: [^\n]*(?:value|resource)\([^)]*\)=([^\n ]+)', text):
                    print(f"      meta  {m.group(1)} = {m.group(2)}")
            i = j
        else:
            i += 1
