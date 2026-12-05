"""Textures for the Nether/End dig sites: suspicious soul sand and suspicious end stone, dusted 0..3.

The light/dark pattern of the vanilla dig marks (suspicious sand/gravel against plain sand/gravel) is carried
over onto soul sand / end stone, so each dusted stage matches the vanilla one.

Usage: python tools/art/suspicious_blocks.py <minecraft-client.jar> <src/main/resources/assets/meow_archaeology>
"""
import io
import sys
import zipfile

from PIL import Image

# The marks are faint on the darker and busier bases, so they are made a bit stronger.
CONTRAST = 1.8

# (our block, its base texture, vanilla suspicious block, that block's plain base)
BLOCKS = [("suspicious_soul_sand", "soul_sand", "suspicious_gravel", "gravel"),
          ("suspicious_end_stone", "end_stone", "suspicious_sand", "sand")]


def lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2] + 1.0


def make(base, susp, plain):
    """Carries the light/dark pattern of the vanilla dig marks (suspicious vs plain) onto the new base."""
    out = base.copy()
    bp, sp, pp = base.load(), susp.load(), plain.load()
    op = out.load()
    for y in range(16):
        for x in range(16):
            ratio = lum(sp[x, y]) / lum(pp[x, y])
            if abs(ratio - 1.0) < 0.06:
                continue
            ratio = max(0.45, min(1.5, 1.0 + (ratio - 1.0) * CONTRAST))
            r, g, b, a = bp[x, y]
            op[x, y] = (min(255, int(r * ratio)), min(255, int(g * ratio)), min(255, int(b * ratio)), a)
    return out


def main(jar_path, out):
    jar = zipfile.ZipFile(jar_path)

    def tex(name):
        return Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/block/{name}.png"))).convert("RGBA").crop((0, 0, 16, 16))

    for name, base, susp, plain in BLOCKS:
        for k in range(4):
            make(tex(base), tex(f"{susp}_{k}"), tex(plain)).save(f"{out}/textures/block/{name}_{k}.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
