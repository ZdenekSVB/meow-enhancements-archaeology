"""Generates the tiered brush textures by recoloring the copper band of the vanilla brush.

Usage: python tools/art/brushes.py <minecraft-client.jar> <output dir>
Needs Pillow. The vanilla texture is read from the jar, never copied into the repo as-is.
"""
import io
import sys
import zipfile

from PIL import Image

# Copper band pixels of the vanilla brush, dark -> light.
COPPER = [(109, 52, 33), (165, 73, 38), (193, 90, 54), (252, 153, 130), (251, 195, 182)]

MATERIALS = {
    "golden_brush": "assets/minecraft/textures/item/gold_ingot.png",
    "diamond_brush": "assets/minecraft/textures/item/diamond.png",
    "emerald_brush": "assets/minecraft/textures/item/emerald.png",
    "netherite_brush": "assets/minecraft/textures/item/netherite_ingot.png",
}


def luminance(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def palette(image, steps):
    pixels = image.get_flattened_data() if hasattr(image, "get_flattened_data") else image.getdata()
    colors = sorted({p[:3] for p in pixels if p[3] > 0}, key=luminance)
    # Skip the darkest outline shades so the band does not turn into a black blob.
    colors = colors[len(colors) // 6:]
    return [colors[round(i * (len(colors) - 1) / (steps - 1))] for i in range(steps)]


def main(jar_path, out_dir):
    with zipfile.ZipFile(jar_path) as jar:
        brush = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/brush.png"))).convert("RGBA")
        for name, source in MATERIALS.items():
            material = Image.open(io.BytesIO(jar.read(source))).convert("RGBA")
            target = palette(material, len(COPPER))
            mapping = dict(zip(COPPER, target))
            out = brush.copy()
            for y in range(out.height):
                for x in range(out.width):
                    r, g, b, a = out.getpixel((x, y))
                    if a and (r, g, b) in mapping:
                        out.putpixel((x, y), (*mapping[(r, g, b)], a))
            out.save(f"{out_dir}/{name}.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
