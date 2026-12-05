"""Generates the archaeologist table GUI background.

Usage: python tools/art/content.py <minecraft-client.jar> <src/main/resources/assets/meow_archaeology>
Needs Pillow. Vanilla textures are read from the jar and only reused as building blocks.
Item and block textures come from final.py (the chosen styles). shard() and icon() are the old placeholders,
no longer written into the mod.
"""
import io
import random
import sys
import zipfile

from PIL import Image, ImageDraw

SITES = {  # base, crust
    "desert": ((219, 196, 140), (176, 145, 92)),
    "ocean": ((110, 170, 160), (70, 110, 100)),
    "trail": ((178, 110, 80), (120, 80, 60)),
    "nether": ((140, 50, 50), (80, 40, 40)),
    "end": ((225, 225, 170), (160, 150, 120)),
}
ARTIFACTS = {  # main color, accent
    "scarab_amulet": ((40, 150, 130), (230, 190, 60)),
    "sun_disk": ((240, 190, 50), (200, 110, 30)),
    "tide_shell": ((120, 190, 220), (240, 230, 210)),
    "drowned_crown": ((70, 120, 110), (90, 200, 180)),
    "pilgrim_lantern": ((150, 100, 60), (255, 210, 120)),
    "ancestor_chronicle": ((120, 70, 45), (230, 215, 170)),
    "withered_bone": ((60, 60, 60), (150, 150, 140)),
    "nether_heart": ((170, 30, 40), (255, 140, 60)),
    "shulker_pearl": ((170, 120, 180), (240, 220, 240)),
    "void_eye": ((60, 30, 90), (120, 230, 190)),
}
SHARD = [(3, 5), (7, 2), (12, 4), (13, 9), (10, 13), (5, 12), (2, 9)]


def shade(c, d):
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)


def shard(base, crust=None, seed=0):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    d.polygon(SHARD, fill=shade(base, 0), outline=shade(base, -70))
    for x, y in [(6, 4), (7, 4), (5, 5), (4, 6)]:
        im.putpixel((x, y), shade(base, 45))
    for _ in range(30 if crust else 5):
        x, y = rnd.randint(3, 12), rnd.randint(4, 12)
        if im.getpixel((x, y))[3] and im.getpixel((x, y))[:3] != shade(base, -70)[:3]:
            im.putpixel((x, y), shade(crust, rnd.randint(-15, 15)) if crust else shade(base, 35))
    return im


def icon(name, main, accent):
    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)
    dark = shade(main, -70)
    if name == "scarab_amulet":
        d.line([(8, 1), (8, 3)], fill=shade(accent, -40))
        d.ellipse([4, 3, 11, 13], fill=shade(main, 0), outline=dark)
        d.line([(8, 5), (8, 12)], fill=dark)
        d.rectangle([6, 2, 9, 4], fill=shade(accent, 0))
        for x, y in [(3, 6), (12, 6), (3, 10), (12, 10)]:
            im.putpixel((x, y), dark)
    elif name == "sun_disk":
        for x, y in [(8, 1), (8, 14), (1, 8), (14, 8), (3, 3), (12, 3), (3, 12), (12, 12)]:
            d.line([(8, 8), (x, y)], fill=shade(accent, 0))
        d.ellipse([4, 4, 12, 12], fill=shade(main, 0), outline=shade(accent, -30))
        d.point([(6, 6), (7, 6)], fill=shade(main, 60))
    elif name == "tide_shell":
        d.pieslice([2, 3, 14, 15], 180, 360, fill=shade(main, 0), outline=dark)
        d.rectangle([6, 9, 10, 12], fill=shade(main, -20), outline=dark)
        for x in (4, 6, 8, 10, 12):
            d.line([(8, 9), (x, 4)], fill=shade(accent, 0))
    elif name == "drowned_crown":
        d.rectangle([2, 8, 13, 12], fill=shade(main, 0), outline=dark)
        d.polygon([(2, 8), (2, 3), (5, 7), (8, 2), (11, 7), (13, 3), (13, 8)], fill=shade(main, 15), outline=dark)
        for x in (4, 8, 11):
            im.putpixel((x, 10), shade(accent, 0))
    elif name == "pilgrim_lantern":
        d.rectangle([7, 1, 8, 2], fill=dark)
        d.rectangle([4, 3, 11, 4], fill=shade(main, 0), outline=dark)
        d.rectangle([5, 5, 10, 12], fill=shade(accent, 0), outline=dark)
        d.rectangle([4, 13, 11, 14], fill=shade(main, 0), outline=dark)
        d.point([(7, 8), (8, 8), (7, 9)], fill=(255, 255, 230, 255))
    elif name == "ancestor_chronicle":
        d.rectangle([2, 2, 13, 13], fill=shade(main, 0), outline=dark)
        d.rectangle([4, 3, 13, 12], fill=shade(accent, 0), outline=shade(accent, -60))
        d.line([(6, 5), (11, 5)], fill=shade(accent, -80))
        d.line([(6, 7), (11, 7)], fill=shade(accent, -80))
        d.line([(6, 9), (9, 9)], fill=shade(accent, -80))
    elif name == "withered_bone":
        d.line([(3, 12), (12, 3)], fill=shade(accent, 0), width=2)
        for x, y in [(2, 11), (3, 13), (11, 2), (13, 3)]:
            d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=shade(main, 20))
    elif name == "nether_heart":
        d.polygon([(8, 14), (2, 7), (2, 4), (4, 2), (6, 2), (8, 4), (10, 2), (12, 2), (14, 4), (14, 7)],
                  fill=shade(main, 0), outline=dark)
        d.point([(4, 4), (5, 4), (4, 5)], fill=shade(accent, 0))
        d.line([(8, 6), (8, 10)], fill=shade(accent, -20))
    elif name == "shulker_pearl":
        d.ellipse([3, 3, 12, 12], fill=shade(main, 0), outline=dark)
        d.ellipse([5, 5, 9, 9], fill=shade(accent, 0))
    elif name == "void_eye":
        d.ellipse([2, 4, 13, 11], fill=shade(accent, 0), outline=dark)
        d.ellipse([5, 5, 10, 10], fill=shade(main, 0))
        d.point([(7, 7)], fill=(255, 255, 255, 255))
    return im


def main(jar_path, out):
    jar = zipfile.ZipFile(jar_path)

    def tex(path):
        return Image.open(io.BytesIO(jar.read(path))).convert("RGBA")

    # GUI: the vanilla crafting table panel with our slots rearranged (see ArchaeologistTableMenu).
    crafting = tex("assets/minecraft/textures/gui/container/crafting_table.png")
    furnace = tex("assets/minecraft/textures/gui/container/furnace.png")
    gui = crafting.copy()
    panel = crafting.getpixel((10, 10))
    ImageDraw.Draw(gui).rectangle([7, 15, 168, 78], fill=panel)
    slot = crafting.crop((29, 16, 47, 34))
    big = crafting.crop((119, 30, 145, 56))
    arrow = furnace.crop((79, 34, 103, 50))
    for x, y in [(8, 17), (8, 53)] + [(56 + c * 18, 17 + r * 18) for r in range(3) for c in range(3)]:
        gui.paste(slot, (x - 1, y - 1))
    gui.paste(big, (146 - 5, 35 - 5))
    gui.paste(arrow, (28, 34))
    gui.paste(arrow, (114, 34))
    gui.save(f"{out}/textures/gui/container/archaeologist_table.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
