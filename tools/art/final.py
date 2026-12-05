"""Writes the chosen item and block textures into the mod (choice of 5 Dec 2026, Navrhy/textury-kolo2.html):
artifacts E (animated), pieces H (painted sherd), fragments L (broken corner of the suspicious block), table N
(sorting trays on the sieve table).

Usage: python tools/art/final.py <minecraft-client.jar> <src/main/resources/assets/meow_archaeology>
The GUI background still comes from content.py.
"""
import io
import json
import os
import sys
import zipfile

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import artifacts as A  # noqa: E402
import round2 as R  # noqa: E402
from texture_variants import iso  # noqa: E402

FRAMETIME = 3  # ticks per frame, 8 frames = 1.2 s loop


def main(jar_path, out):
    jar = zipfile.ZipFile(jar_path)

    def tex(path):
        return Image.open(io.BytesIO(jar.read(path))).convert("RGBA").crop((0, 0, 16, 16))

    names = {"sand", "gravel", "coarse_dirt", "soul_sand", "end_stone", "suspicious_sand_2", "suspicious_gravel_2",
             "suspicious_gravel_1", "spruce_planks", "stripped_spruce_log"}
    blocks = {n: tex(f"assets/minecraft/textures/block/{n}.png") for n in names}
    sherd = R.sherd_mask(tex("assets/minecraft/textures/item/archer_pottery_sherd.png"))
    item = f"{out}/textures/item"
    block = f"{out}/textures/block"

    for n in A.NAMES:
        strip = Image.new("RGBA", (16, 16 * R.FRAMES), (0, 0, 0, 0))
        for k in range(R.FRAMES):
            strip.alpha_composite(A.draw(n, (k + 0.5) / R.FRAMES), (0, 16 * k))
        strip.save(f"{item}/{n}.png")
        with open(f"{item}/{n}.png.mcmeta", "w", encoding="utf-8") as f:
            json.dump({"animation": {"frametime": FRAMETIME, "interpolate": False}}, f, indent=2)
            f.write("\n")
        R.piece_h(n, sherd).save(f"{item}/{n}_piece.png")
    for site in R.SOILS:
        R.fragment_l(site, blocks, iso).save(f"{item}/{site}_encrusted_fragment.png")

    side = R.table_side(blocks)
    brush = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/brush.png"))).convert("RGBA").resize((8, 8), Image.NEAREST)
    front = side.copy()
    front.alpha_composite(brush, (6, 11))
    R.top_n(blocks).save(f"{block}/archaeologist_table_top.png")
    side.save(f"{block}/archaeologist_table_side.png")
    front.save(f"{block}/archaeologist_table_front.png")
    blocks["spruce_planks"].save(f"{block}/archaeologist_table_bottom.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
