#!/usr/bin/env python3
"""Read-only: print the KTX1 header of a stock Home cubemap, to learn the exact format to generate.
usage: ktx-header.py <apk> <entry>"""
import struct, sys, zipfile

apk, entry = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk) as z:
    data = z.read(entry)
print(f"{entry}: {len(data)} bytes")
if data[:12] != b"\xabKTX 11\xbb\r\n\x1a\n":
    print("not a KTX 1.1 file; first 16 bytes:", data[:16].hex())
    sys.exit(0)
(endian, gltype, gltypesize, glformat, glinternal, glbaseinternal, w, h, depth,
 arrays, faces, mips, kvbytes) = struct.unpack("<13I", data[12:12 + 52])
names = {0x9274: "ETC2_RGB8", 0x9278: "ETC2_RGBA8", 0x8D64: "ETC1_RGB8", 0x93B0: "ASTC_4x4",
         0x93B1: "ASTC_5x4", 0x93B2: "ASTC_5x5", 0x93B7: "ASTC_8x8", 0x1908: "RGBA", 0x1907: "RGB"}
print(f"endianness 0x{endian:08x}  glType 0x{gltype:x}  glFormat 0x{glformat:x}")
print(f"glInternalFormat 0x{glinternal:x} ({names.get(glinternal, '?')})  baseInternal 0x{glbaseinternal:x}")
print(f"size {w}x{h}  depth {depth}  arrayElements {arrays}  faces {faces}  mipLevels {mips}  kvBytes {kvbytes}")
kv = data[64:64 + kvbytes]
print("key/value:", kv[:200])
