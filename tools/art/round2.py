"""Round 2 of the texture choice: refined artifacts (D/E/F), sherd pieces (G/H/I), block-like lumps (J/K/L)
and sieve table tops (M/N/O).

Usage: python tools/art/round2.py <minecraft-client.jar> <out-dir> [assets-dir]
"""
import io
import math
import os
import random
import sys
import zipfile

from PIL import Image, ImageDraw

import artifacts as A
from relief import LIGHT, Layer, render, sd_poly

T = (0, 0, 0, 0)
FRAMES = 8


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c[:3])


def mul(c, f):
    return clamp([v * f for v in c[:3]])


def mix(a, b, t):
    return clamp([a[i] * (1 - t) + b[i] * t for i in range(3)])


# ---------------------------------------------------------------- mask relief (for shapes given as pixel sets)
def distance_field(mask):
    edge = [(x, y) for x in range(-1, 17) for y in range(-1, 17) if (x, y) not in mask]
    field = {}
    for x, y in mask:
        field[(x, y)] = min(math.hypot(x - ex, y - ey) for ex, ey in edge) - 0.5
    return field


def lit_mask(mask, bevel=2.0, height=2.0, extra=None):
    """Per-pixel light factor (0..1) for a pixel set, like relief.render does for analytic shapes."""
    field = distance_field(mask)

    def h(x, y):
        if (x, y) not in mask:
            return 0.0
        t = min(field[(x, y)] / bevel, 1.0)
        v = height * math.sqrt(max(0.0, 1 - (1 - t) ** 2))
        return v + (extra(x, y) if extra else 0)

    light = {}
    for x, y in mask:
        dx = (h(x + 1, y) - h(x - 1, y)) / 2
        dy = (h(x, y + 1) - h(x, y - 1)) / 2
        n = (-dx, -dy, 1.0)
        m = math.sqrt(sum(v * v for v in n))
        diff = max(0.0, sum(a * b / m for a, b in zip(n, LIGHT)))
        light[(x, y)] = diff
    return light


def ramp_fill(mask, ramp, bevel=2.0, height=2.0, extra=None, tone=None):
    light = lit_mask(mask, bevel, height, extra)
    im = Image.new("RGBA", (16, 16), T)
    for (x, y), d in light.items():
        i = round(min(1.0, 0.08 + 0.92 * d ** 1.3) * (len(ramp) - 1)) + (tone(x, y) if tone else 0)
        im.putpixel((x, y), ramp[max(0, min(len(ramp) - 1, i))] + (255,))
    return outline(im, mask, ramp[0], ramp[1])


def tex_fill(mask, tex, bevel=2.5, height=2.0, extra=None, shift=(0, 0)):
    light = lit_mask(mask, bevel, height, extra)
    im = Image.new("RGBA", (16, 16), T)
    for (x, y), d in light.items():
        c = tex.getpixel(((x + shift[0]) % 16, (y + shift[1]) % 16))[:3]
        im.putpixel((x, y), mul(c, 0.55 + 0.75 * d) + (255,))
    dark = darkest(tex)
    return outline(im, mask, mul(dark, 0.55), mul(dark, 0.8))


def darkest(tex):
    px = [p[:3] for p in tex.convert("RGBA").get_flattened_data() if p[3]]
    return min(px, key=lambda c: sum(c))


def outline(im, mask, dark, lit):
    out = im.copy()
    for x in range(16):
        for y in range(16):
            if (x, y) in mask:
                continue
            right_or_below = (x + 1, y) in mask or (x, y + 1) in mask
            left_or_above = (x - 1, y) in mask or (x, y - 1) in mask
            if left_or_above:
                out.putpixel((x, y), tuple(dark) + (255,))
            elif right_or_below:
                out.putpixel((x, y), tuple(lit) + (255,))
    return out


def paste_over(base, top, at=(0, 0)):
    base = base.copy()
    base.alpha_composite(top, at)
    return base


# ---------------------------------------------------------------- pieces: sherds
GLYPH9 = {
    "scarab_amulet": ["....#....", "...###...", "#..###..#", "##.###.##", ".#######.", "..#####..", "...###...", "..#.#.#..", "........."],
    "sun_disk": ["#...#...#", ".#..#..#.", "...###...", "..#####..", "#########", "..#####..", "...###...", ".#..#..#.", "#...#...#"],
    "tide_shell": ["...###...", ".#######.", "#.#.#.#.#", "#.#.#.#.#", ".#.#.#.#.", "..#.#.#..", "...###...", "..##.##..", "........."],
    "drowned_crown": [".........", "#...#...#", "#..###..#", "##.###.##", "#########", "#.#.#.#.#", "#########", ".........", "........."],
    "pilgrim_lantern": ["...###...", "...#.#...", "..#####..", ".#.....#.", ".#..#..#.", ".#.###.#.", ".#.....#.", "..#####..", "........."],
    "ancestor_chronicle": [".#######.", "##.....#.", "##.###.#.", "##.#.#.#.", "##.###.#.", "##.....#.", ".#######.", "..######.", "........."],
    "withered_bone": ["......##.", ".....####", "....##.#.", "...##....", "..##.....", ".#.##....", "####.....", ".##......", "........."],
    "nether_heart": [".##...##.", "####.####", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....", "........."],
    "shulker_pearl": [".#######.", "#.......#", "...###...", "..#####..", "..#####..", "#..###..#", "##.....##", ".#######.", "........."],
    "void_eye": [".........", "..#####..", ".#.....#.", "#..###..#", "#.##.##.#", "#..###..#", ".#.....#.", "..#####..", "........."],
}
TERRACOTTA = [(71, 37, 29), (82, 45, 37), (94, 55, 47), (105, 59, 49), (117, 66, 54), (131, 73, 59), (144, 80, 65), (159, 89, 73)]
PAINT = {  # body colour, line colour for the painted sherd
    "scarab_amulet": ((52, 94, 195), (233, 177, 21)), "sun_disk": ((233, 177, 21), (170, 15, 1)),
    "tide_shell": ((235, 240, 245), (40, 120, 130)), "drowned_crown": ((85, 154, 138), (240, 240, 230)),
    "pilgrim_lantern": ((255, 203, 0), (160, 60, 0)), "ancestor_chronicle": ((132, 72, 34), (233, 177, 21)),
    "withered_bone": ((52, 46, 46), (41, 223, 235)), "nether_heart": ((170, 34, 48), (255, 160, 20)),
    "shulker_pearl": ((196, 166, 214), (108, 72, 107)), "void_eye": ((20, 10, 34), (41, 223, 235)),
}
MATERIAL = {  # ramp for the material shard
    "scarab_amulet": A.LAPIS, "sun_disk": A.GOLD, "tide_shell": A.SHELL, "drowned_crown": A.PRISMARINE,
    "pilgrim_lantern": A.BRONZE, "ancestor_chronicle": A.LEATHER, "withered_bone": A.ASH, "nether_heart": A.CRIMSON,
    "shulker_pearl": A.SHULKER, "void_eye": A.VOID,
}
INLAY = {
    "scarab_amulet": A.GOLD, "sun_disk": A.RUBY, "tide_shell": A.PEARL, "drowned_crown": A.GOLD,
    "pilgrim_lantern": A.FLAME, "ancestor_chronicle": A.GOLD, "withered_bone": A.SOUL, "nether_heart": A.LAVA,
    "shulker_pearl": A.LAVENDER, "void_eye": A.IRIS,
}


def sherd_mask(jar_tex):
    return {(x, y) for x in range(16) for y in range(16) if jar_tex.getpixel((x, y))[3]}


def glyph_cells(name, ox=3, oy=3):
    return {(ox + x, oy + y) for y, r in enumerate(GLYPH9[name]) for x, ch in enumerate(r) if ch == "#"}


def piece_g(name, mask):
    """Vanilla-style sherd: the vanilla shape and terracotta tones, glyph pressed in like vanilla stamps."""
    cells = glyph_cells(name, 3, 4) & mask
    im = ramp_fill(mask, TERRACOTTA, 1.6, 1.6, tone=lambda x, y: -1 if (x + y * 3) % 7 == 0 else 0)
    for x, y in cells:
        im.putpixel((x, y), TERRACOTTA[0] + (255,))
        below = (x, y + 1)
        if below in mask and below not in cells:
            im.putpixel(below, TERRACOTTA[6] + (255,))
    return im


def piece_h(name, mask):
    """Painted sherd: lighter fired clay with the motif painted in the artifact's colours."""
    clay = [mix(c, (230, 170, 120), 0.35) for c in TERRACOTTA]
    body, accent = PAINT[name]
    line = mul(body, 0.4) if sum(body) > 200 else mul(accent, 0.45)
    cells = glyph_cells(name, 3, 4) & mask
    im = ramp_fill(mask, clay, 1.6, 1.6)
    for x, y in cells:
        im.putpixel((x, y), body + (255,))
        for nx, ny in ((x + 1, y), (x, y + 1)):
            if (nx, ny) in mask and (nx, ny) not in cells:
                im.putpixel((nx, ny), line + (255,))
    return im


def piece_i(name):
    """Shard of the artifact's own material, broken edges, a bit of its inlay."""
    rnd = random.Random(name)
    pts = []
    for k in range(7):
        a = k / 7 * 2 * math.pi + rnd.uniform(-0.25, 0.25)
        r = rnd.uniform(4.6, 6.8)
        pts.append((8 + math.cos(a) * r, 8.2 + math.sin(a) * r * 0.9))
    mask = {(x, y) for x in range(16) for y in range(16) if sd_poly(x + 0.5, y + 0.5, pts) > 0}
    ramp = MATERIAL[name]
    cells = {(x, y) for x, y in glyph_cells(name, 3, 3) if (x, y) in mask and x + y < 15}
    im = ramp_fill(mask, ramp, 1.4, 1.6, extra=lambda x, y: -0.6 if (x, y) in cells else 0)
    inlay = INLAY[name]
    for x, y in cells:
        im.putpixel((x, y), inlay[min(len(inlay) - 1, 2 + (x + y) % 2)] + (255,))
    return im


# ---------------------------------------------------------------- fragments: block-like lumps
SOILS = {"desert": "sand", "ocean": "gravel", "trail": "coarse_dirt", "nether": "soul_sand", "end": "end_stone"}
SUSPICIOUS = {"desert": "suspicious_sand_2", "ocean": "suspicious_gravel_2", "trail": "suspicious_gravel_1",
              "nether": "soul_sand", "end": "end_stone"}
RELIC = {"desert": A.GOLD, "ocean": A.PRISMARINE, "trail": A.BRONZE, "nether": A.CRIMSON, "end": A.SHULKER}


def lump(seed, rx, ry, cx=8.0, cy=8.6, k=10):
    rnd = random.Random(seed)
    bumps = [rnd.uniform(-0.12, 0.12) for _ in range(k)]
    mask = set()
    for x in range(16):
        for y in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            a = (math.atan2(dy, dx) + math.pi) / (2 * math.pi) * k
            i = int(a) % k
            f = a - int(a)
            b = bumps[i] * (1 - f) + bumps[(i + 1) % k] * f
            if (dx / rx) ** 2 + (dy / ry) ** 2 <= (1 + b) ** 2:
                mask.add((x, y))
    return mask


def relic_bit(im, site, at, shape=((0, 1), (1, 0), (1, 1), (2, 0), (2, 1), (1, 2))):
    ramp = RELIC[site]
    ox, oy = at
    cells = {(ox + x, oy + y) for x, y in shape}
    for x, y in cells:
        lit = (x - 1, y) not in cells or (x, y - 1) not in cells
        im.putpixel((x, y), ramp[-2 if lit else 2] + (255,))
    for x, y in cells:
        for nx, ny in ((x + 1, y), (x, y + 1), (x - 1, y), (x, y - 1)):
            if (nx, ny) not in cells and 0 <= nx < 16 and 0 <= ny < 16 and not im.getpixel((nx, ny))[3]:
                im.putpixel((nx, ny), ramp[0] + (255,))
    return im


def fragment_j(site, blocks):
    """Lump: a rounded clod of the site's soil, lit like a ball, a find peeking out."""
    mask = lump(site, 6.0, 5.2)
    im = tex_fill(mask, blocks[SOILS[site]], 3.0, 3.0)
    relic_bit(im, site, (9, 4))
    return im


def fragment_k(site, blocks):
    """Heap: a little pile of the soil with loose grains around it and a find on top."""
    mask = {(x, y) for x in range(16) for y in range(16) if y + 0.5 >= 13.8 - 9.2 * (1 - ((x + 0.5 - 8) / 7.0) ** 2) and y <= 13 and 1 <= x <= 14}
    im = tex_fill(mask, blocks[SOILS[site]], 3.5, 3.0, shift=(3, 5))
    relic_bit(im, site, (7, 4), ((0, 1), (1, 0), (1, 1), (2, 1)))
    tex = blocks[SOILS[site]]
    for x, y in ((1, 14), (14, 14), (3, 14)):
        if not im.getpixel((x, y))[3]:
            im.putpixel((x, y), mul(tex.getpixel((x, 7))[:3], 0.8) + (255,))
    return im


def fragment_l(site, blocks, iso):
    """Broken-off corner of the suspicious block itself, with the find in the break."""
    tex = blocks[SUSPICIOUS[site]]
    cube = iso(tex, tex, tex, 14)
    im = Image.new("RGBA", (16, 16), T)
    im.alpha_composite(cube, (1, 1))
    d = ImageDraw.Draw(im)
    d.polygon([(9, 0), (16, 0), (16, 8), (13, 7), (11, 4), (9, 3)], fill=T)  # broken corner
    inner = mul(darkest(tex), 0.9)
    for x, y in ((10, 4), (11, 5), (12, 6), (12, 7), (10, 3)):
        if im.getpixel((x, y))[3]:
            im.putpixel((x, y), inner + (255,))
    relic_bit(im, site, (10, 5), ((0, 0), (1, 0), (1, 1)))
    mask = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
    return outline(im, mask, mul(darkest(tex), 0.5), mul(darkest(tex), 0.75))


# ---------------------------------------------------------------- table: new tops for the sieve table, side retouched
def table_side(blocks):
    planks, log = blocks["spruce_planks"], blocks["stripped_spruce_log"]
    side = planks.copy()
    side.paste(log.crop((0, 0, 16, 3)), (0, 0))
    d = ImageDraw.Draw(side)
    for y in range(4, 16):  # interior gets lighter towards the bottom shelf
        d.line([(2, y), (13, y)], fill=mix((30, 22, 16), (58, 42, 30), (y - 4) / 11) + (255,))
    d.rectangle([0, 3, 1, 15], fill=mul(darkest(log), 1.5) + (255,))
    d.rectangle([14, 3, 15, 15], fill=mul(darkest(log), 1.5) + (255,))
    d.line([(0, 3), (0, 15)], fill=mul(darkest(log), 1.1) + (255,))
    d.line([(2, 10), (13, 10)], fill=mul(planks.getpixel((5, 5))[:3], 1.0) + (255,))
    d.line([(2, 11), (13, 11)], fill=mul(planks.getpixel((5, 5))[:3], 0.7) + (255,))
    pot = {(4, 5): 2, (5, 5): 2, (6, 5): 1, (5, 6): 0, (3, 7): 2, (4, 7): 2, (5, 7): 1, (6, 7): 1, (7, 7): 0,
           (3, 8): 2, (4, 8): 1, (5, 8): 1, (6, 8): 1, (7, 8): 0, (4, 9): 1, (5, 9): 0, (6, 9): 0}
    tones = [(120, 62, 44), (160, 88, 62), (196, 120, 84)]  # decorated pot on the shelf
    for (x, y), c in pot.items():
        side.putpixel((x, y), tones[c] + (255,))
    for x, y, c in ((9, 9, (205, 198, 165)), (10, 8, (232, 229, 210)), (11, 9, (205, 198, 165)), (12, 9, (150, 140, 120))):
        side.putpixel((x, y), c + (255,))  # bone and sherd
    for x in range(3, 13):
        side.putpixel((x, 13), (35, 26, 18, 255))
    return side


def sieve_frame(top, log):
    for x in range(16):
        for y in range(16):
            if x < 2 or y < 2 or x > 13 or y > 13:
                top.putpixel((x, y), log.getpixel((x, y)))
    for cx, cy in ((0, 0), (14, 0), (0, 14), (14, 14)):  # iron corner brackets
        for dx in range(2):
            for dy in range(2):
                top.putpixel((cx + dx, cy + dy), (120, 120, 126, 255) if (dx + dy) % 2 == 0 else (90, 90, 96, 255))
    return top


def top_m(blocks):
    """Fine mesh sieve with gravel and finds lying in it."""
    gravel, log = blocks["gravel"], blocks["stripped_spruce_log"]
    top = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            c = mul(gravel.getpixel((x, y))[:3], 0.75)
            if x % 2 == 0 or y % 2 == 0:
                c = mix(c, (190, 190, 196), 0.55)
            top.putpixel((x, y), c + (255,))
    finds = {(5, 5): (196, 120, 84), (6, 5): (170, 95, 66), (5, 6): (140, 74, 52), (9, 9): (233, 229, 210), (10, 10): (232, 229, 210),
             (11, 11): (205, 198, 165), (10, 5): (250, 214, 74), (6, 10): (85, 154, 138)}
    for p, c in finds.items():
        top.putpixel(p, c + (255,))
    return sieve_frame(top, log)


def top_n(blocks):
    """Four sorting trays: sand, gravel, dirt and the clean finds."""
    log = blocks["stripped_spruce_log"]
    planks = blocks["spruce_planks"]
    top = Image.new("RGBA", (16, 16))
    trays = [("sand", (2, 2)), ("gravel", (8, 2)), ("coarse_dirt", (2, 8)), ("spruce_planks", (8, 8))]
    for name, (ox, oy) in trays:
        tex = blocks[name]
        for x in range(6):
            for y in range(6):
                c = tex.getpixel((ox + x, oy + y))[:3]
                if x == 0 or y == 0:
                    c = mul(c, 0.7)
                top.putpixel((ox + x, oy + y), c + (255,))
    for x in range(16):
        for y in (7, 8):
            top.putpixel((x, y), planks.getpixel((x, y)))
            top.putpixel((y, x), planks.getpixel((y, x)))
    for p, c in {(10, 10): (196, 120, 84), (11, 10): (170, 95, 66), (12, 12): (232, 229, 210), (11, 12): (205, 198, 165),
                 (13, 10): (250, 214, 74)}.items():
        top.putpixel(p, c + (255,))
    return sieve_frame(top, log)


def top_o(blocks):
    """Sieve on one half, a parchment map with the dig marked on the other."""
    gravel, log = blocks["gravel"], blocks["stripped_spruce_log"]
    top = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            if x < 8:
                c = mul(gravel.getpixel((x, y))[:3], 0.75)
                if x % 3 == 0 or y % 3 == 0:
                    c = mix(c, (200, 190, 160), 0.5)
            else:
                c = (228, 214, 172) if (x + y) % 5 else (210, 194, 150)
            top.putpixel((x, y), c + (255,))
    for x, y in ((9, 4), (10, 5), (11, 5), (12, 6), (11, 8), (10, 9), (11, 10)):
        top.putpixel((x, y), (120, 90, 60, 255))  # path on the map
    for x, y in ((11, 11), (13, 11), (12, 12), (11, 13), (13, 13)):
        top.putpixel((x, y), (180, 30, 30, 255))  # the X
    for y in range(2, 14):
        top.putpixel((8, y), (92, 66, 40, 255))
    return sieve_frame(top, log)


def main(jar_path, out, assets=None):
    jar = zipfile.ZipFile(jar_path)

    def tex(path):
        return Image.open(io.BytesIO(jar.read(path))).convert("RGBA").crop((0, 0, 16, 16))

    block_names = {"sand", "gravel", "coarse_dirt", "soul_sand", "end_stone", "suspicious_sand_2", "suspicious_gravel_2",
                   "suspicious_gravel_1", "spruce_planks", "stripped_spruce_log"}
    blocks = {n: tex(f"assets/minecraft/textures/block/{n}.png") for n in block_names}
    sherd = sherd_mask(tex("assets/minecraft/textures/item/archer_pottery_sherd.png"))
    sys.path.insert(0, os.path.dirname(__file__))
    from texture_variants import iso

    def save(rel, im):
        path = f"{out}/{rel}.png"
        os.makedirs(os.path.dirname(path), exist_ok=True)
        im.save(path)

    for n in A.NAMES:
        save(f"artifact/still/{n}", A.draw(n, 0))
        strip = Image.new("RGBA", (16, 16 * FRAMES), T)
        for k in range(FRAMES):
            strip.alpha_composite(A.draw(n, (k + 0.5) / FRAMES), (0, 16 * k))
        save(f"artifact/anim/{n}", strip)
        save(f"piece/G/{n}", piece_g(n, sherd))
        save(f"piece/H/{n}", piece_h(n, sherd))
        save(f"piece/I/{n}", piece_i(n))
    for site in SOILS:
        save(f"fragment/J/{site}", fragment_j(site, blocks))
        save(f"fragment/K/{site}", fragment_k(site, blocks))
        save(f"fragment/L/{site}", fragment_l(site, blocks, iso))
    side = table_side(blocks)
    brush = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/brush.png"))).convert("RGBA").resize((8, 8), Image.NEAREST)
    front = side.copy()
    front.alpha_composite(brush, (6, 11))
    for key, top in (("M", top_m(blocks)), ("N", top_n(blocks)), ("O", top_o(blocks))):
        save(f"table/{key}/top", top)
        save(f"table/{key}/side", side)
        save(f"table/{key}/front", front)
        save(f"table/{key}/iso", iso(top, front, side, 128))
    if assets:
        old = {f: Image.open(f"{assets}/textures/block/archaeologist_table_{f}.png").convert("RGBA") for f in ("top", "side", "front")}
        save("table/old/iso", iso(old["top"], old["front"], old["side"], 128))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else None)
