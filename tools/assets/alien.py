#!/usr/bin/env python3
"""Writes the alien module's only texture: a plain white tile that silhouettes are tinted from. Run from the repository root."""
import pathlib, struct, zlib

out = pathlib.Path(__file__).resolve().parents[2] / "src/main/resources/assets/dontmove/textures/misc/white.png"
out.parent.mkdir(parents=True, exist_ok=True)
n = 16
chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
out.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", n, n, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress((b"\0" + b"\xff" * 4 * n) * n, 9)) + chunk(b"IEND", b""))
