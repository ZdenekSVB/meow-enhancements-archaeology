"""Three texture styles (A/B/C) for artifacts, pieces, fragments and the table, for the user to pick from.

Usage: python tools/art/texture_variants.py <minecraft-client.jar> <out-dir>
Writes <out-dir>/<group>/<style>/<name>.png (group = artifact, piece, fragment, table) and a contact sheet.
Each style is a different approach, not a recolor:
  artifacts  A shiny treasure (vanilla-like ramps)  B weathered find (patina, cracks, dirt)  C rune tablet (glyph in site stone)
  pieces     A broken-off part of the artifact      B sherd with the glyph                  C rune pebble
  fragments  A lump of site soil                    B shard half buried in crust            C chunk of rock with a glowing crack
  table      A sand tray                            B stone counter                         C sifting sieve
"""
import colorsys
import io
import math
import os
import random
import sys
import zipfile

from PIL import Image, ImageDraw

T = (0, 0, 0, 0)

# ---------------------------------------------------------------- artifact shapes
# Letters: o outline, d/b/l/h body ramp, e/a/A accent ramp, x/X extra. 8-char rows are mirrored (h -> l on the right).
SHAPES = {
    "scarab_amulet": [
        "................", "......eeee......", ".....e....e.....", "......eaae......",
        "......oAAo......", ".....ohllbo.....", "ooo..obllbo..ooo", "oAAaooblbbooaAAo",
        ".oaAaobbbboaAao.", "..oeaobddboaeo..", "...ooobddbooo...", ".....obddbo.....",
        "......oddo......", ".......oo.......", "................", "................"],
    "sun_disk": [
        ".......a", "..a....a", "...a.ooo", "....oblh", "...oblbb", "...obbbx", "...obbxX", "aaaobxXX",
        "aaaobxxx", "...obbxx", "...odbbx", "....oddb", "...a.ooo", "..a....a", ".......a", "........"],
    "tide_shell": [
        "........", "....oooo", "..oolblb", ".olbdlbd", "oblbdlbd", "oblbdlbd", "oblbdlbd", ".odbdlbd",
        ".odbdlbd", "..odbdlb", "...odbdl", "....odbd", "..oaaobd", "..oeeoob", "...ooo.o", "........"],
    "drowned_crown": [
        "................", "................", "................", ".A.....AA.....A.",
        ".o..A..oo..A..o.", ".lo.o.olbo.o.ob.", ".lbolobllbobobd.", ".lbbbbbbbbbbbbd.",
        "oooooooooooooooo", "olbxXbbllbbxXbdo", "olbxxbbbbbbxxbdo", "oddddddddddddddo",
        "oooooooooooooooo", "................", "................", "................"],
    "pilgrim_lantern": [
        "......oo", ".....o..", "......oo", ".....odd", "....odbb", "....oooo", "....oeaa", "....oeaA",
        "....oaAX", "....oaAA", "....oeaa", "....oooo", "....obbb", "....oooo", "........", "........"],
    "ancestor_chronicle": [
        "................", "..oooooooooooo..", ".odllllllllllbo.", ".odlbbbbbbbbbdo.",
        ".odlbbbxxbbbbdo.", ".odlbbxXXxbbbdxo", ".odlbxXbbXxbbdxo", ".odlbbxXXxbbbdxo",
        ".odlbbbxxbbbbdo.", ".odlbbbbbbbbbdo.", ".odbddddddddddo.", ".odAAAAAAAAAAAo.",
        ".odaaaaaaaaaaao.", "..oooooooooooo..", "................", "................"],
    "nether_heart": [
        "........", "..oooo..", ".ohlbbo.", "ohlbbbbo", "olbbbbbb", "obbbbxbb", "obbbbbbx", ".obbbbbx",
        ".odbbbxb", "..odbbbx", "...odbbb", "....odbb", ".....odd", "......oo", "........", "........"],
    "shulker_pearl": [
        "........", "........", ".....ooo", "...oohlb", "..ohhlbb", "..ohlbba", ".olbbaaA", ".olbbaAA",
        ".obbbaAA", ".obbbbaa", "..odbbbb", "..oddbbb", "...ooddd", ".....ooo", "........", "........"],
    "void_eye": [
        "................", "................", "................", "................",
        "....oooooooo....", "..oobbaaaabboo..", ".obbbaAxxAabbbo.", "obbbbahxxAabbbbo",
        "obbbbaAxxAabbbbo", ".obbbaAxxAabbbo.", "..oobbaaaabboo..", "....oooooooo....",
        "................", "................", "................", "................"],
}

PALETTES = {  # o d b l h | e a A | x X
    "scarab_amulet": [(20, 30, 70), (35, 60, 130), (50, 90, 180), (90, 140, 220), (170, 200, 250),
                      (150, 100, 20), (220, 170, 40), (255, 230, 110), (0, 0, 0), (0, 0, 0)],
    "sun_disk": [(110, 60, 10), (190, 130, 20), (235, 185, 45), (255, 225, 100), (255, 250, 200),
                 (200, 100, 20), (250, 150, 40), (255, 200, 80), (190, 40, 30), (255, 120, 80)],
    "tide_shell": [(95, 70, 85), (200, 160, 165), (235, 205, 200), (250, 235, 230), (255, 255, 255),
                   (40, 120, 130), (70, 180, 180), (150, 230, 220), (0, 0, 0), (0, 0, 0)],
    "drowned_crown": [(25, 60, 55), (55, 110, 100), (85, 160, 145), (130, 200, 185), (200, 240, 230),
                      (150, 150, 140), (200, 200, 190), (240, 240, 230), (210, 160, 40), (255, 220, 100)],
    "pilgrim_lantern": [(40, 30, 25), (90, 60, 40), (150, 100, 60), (190, 140, 90), (230, 190, 140),
                        (200, 110, 30), (250, 170, 50), (255, 220, 110), (0, 0, 0), (255, 250, 220)],
    "ancestor_chronicle": [(45, 25, 15), (85, 45, 25), (125, 70, 40), (160, 100, 60), (200, 140, 90),
                           (150, 135, 110), (200, 185, 150), (235, 225, 195), (200, 150, 40), (250, 210, 90)],
    "withered_bone": [(20, 18, 20), (55, 50, 52), (85, 80, 80), (120, 115, 110), (160, 155, 150),
                      (40, 110, 120), (80, 200, 210), (160, 240, 245), (35, 30, 40), (0, 0, 0)],
    "nether_heart": [(50, 5, 10), (110, 15, 25), (170, 30, 40), (215, 70, 70), (250, 140, 130),
                     (0, 0, 0), (0, 0, 0), (0, 0, 0), (255, 130, 30), (255, 210, 90)],
    "shulker_pearl": [(60, 35, 70), (120, 80, 130), (160, 115, 170), (200, 165, 205), (240, 220, 245),
                      (180, 150, 190), (225, 200, 230), (255, 250, 255), (0, 0, 0), (0, 0, 0)],
    "void_eye": [(15, 8, 25), (30, 15, 50), (55, 30, 85), (85, 55, 120), (255, 255, 255),
                 (20, 110, 100), (40, 170, 150), (120, 240, 210), (5, 5, 10), (0, 0, 0)],
}
LETTERS = "odblheaAxX"
METAL = {"scarab_amulet": "eaA", "sun_disk": "dblh", "drowned_crown": "xX", "ancestor_chronicle": "xX", "pilgrim_lantern": "odbl"}

ARTIFACT_SITE = {
    "scarab_amulet": "desert", "sun_disk": "desert", "tide_shell": "ocean", "drowned_crown": "ocean",
    "pilgrim_lantern": "trail", "ancestor_chronicle": "trail", "withered_bone": "nether", "nether_heart": "nether",
    "shulker_pearl": "end", "void_eye": "end",
}
STRONG = {"sun_disk", "drowned_crown", "ancestor_chronicle", "nether_heart", "void_eye"}
GLOW = {  # rune glow color per artifact (style C)
    "scarab_amulet": (90, 170, 255), "sun_disk": (255, 200, 60), "tide_shell": (120, 240, 230),
    "drowned_crown": (80, 255, 200), "pilgrim_lantern": (255, 190, 90), "ancestor_chronicle": (240, 230, 170),
    "withered_bone": (120, 230, 255), "nether_heart": (255, 120, 40), "shulker_pearl": (240, 170, 255),
    "void_eye": (90, 255, 200),
}
GLYPHS = {
    "scarab_amulet": ["..#.#..", "...#...", "#.###.#", ".#####.", "#.###.#", "..###..", "...#..."],
    "sun_disk": ["#..#..#", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "#..#..#"],
    "tide_shell": ["..###..", ".#.#.#.", "#..#..#", "#..#..#", ".#.#.#.", "..###..", "...#..."],
    "drowned_crown": [".......", "#..#..#", "#.###.#", "#######", "#.#.#.#", "#######", "......."],
    "pilgrim_lantern": ["..###..", "...#...", ".#####.", ".#...#.", ".#.#.#.", ".#...#.", ".#####."],
    "ancestor_chronicle": [".#####.", "#.#...#", "#.#.#.#", "#.#...#", "#.#.#.#", "#.#...#", ".#####."],
    "withered_bone": [".....#.", "....###", "...##..", "..##...", ".##....", "###....", ".#....."],
    "nether_heart": [".##.##.", "#######", "#######", ".#####.", "..###..", "...#...", "......."],
    "shulker_pearl": ["..###..", ".#...#.", "#..#..#", "#.###.#", "#..#..#", ".#...#.", "..###.."],
    "void_eye": [".......", "..###..", ".#...#.", "#..#..#", ".#...#.", "..###..", "......."],
}

SITES = {  # soil block, stone block, relic color, crust tint, glow
    "desert": ("suspicious_sand_0", "sandstone", (60, 110, 200), (196, 170, 110), (255, 200, 80)),
    "ocean": ("suspicious_gravel_0", "prismarine", (90, 190, 170), (120, 115, 110), (90, 240, 220)),
    "trail": ("suspicious_gravel_1", "terracotta", (200, 120, 70), (130, 110, 100), (255, 170, 90)),
    "nether": ("soul_sand", "polished_blackstone", (190, 50, 40), (80, 60, 50), (255, 110, 40)),
    "end": ("end_stone", "purpur_block", (170, 110, 190), (210, 210, 160), (210, 150, 255)),
}
SHERD = {"desert": (196, 120, 70), "ocean": (110, 130, 125), "trail": (165, 85, 60), "nether": (70, 45, 45), "end": (200, 190, 140)}


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c[:3])


def mix(a, b, t):
    return clamp([a[i] * (1 - t) + b[i] * t for i in range(3)])


def mul(c, f):
    return clamp([v * f for v in c[:3]])


def rgba(c, a=255):
    return clamp(c) + (a,)


def opaque(im, x, y):
    return 0 <= x < im.width and 0 <= y < im.height and im.getpixel((x, y))[3] > 0


# ---------------------------------------------------------------- letter grids
def grid(name):
    if name == "withered_bone":
        return bone_grid()
    rows = SHAPES[name]
    out = []
    for r in rows:
        if len(r) == 8:
            right = "".join("l" if ch == "h" else ch for ch in reversed(r))
            r = r + right
        assert len(r) == 16, (name, r)
        out.append(r)
    return out


def bone_grid():
    body = set()
    for x in range(16):
        for y in range(16):
            cx, cy = x + 0.5, y + 0.5
            if 3 <= x <= 12 and 15 <= x + y <= 16:
                body.add((x, y))
            for ex, ey in ((13.6, 4.4), (11.6, 2.4), (4.4, 13.6), (2.4, 11.6)):
                if (cx - ex) ** 2 + (cy - ey) ** 2 <= 1.6 ** 2:
                    body.add((x, y))
    return auto_shade(body, spots=[(7, 8), (9, 6), (5, 11)])


def auto_shade(body, spots=()):
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            if (x, y) in body:
                if (x, y) in spots:
                    ch = "x"
                elif (x - 1, y) not in body or (x, y - 1) not in body:
                    ch = "l"
                elif (x + 1, y) not in body or (x, y + 1) not in body:
                    ch = "d"
                else:
                    ch = "b"
            elif any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                ch = "o"
            else:
                ch = "."
            row += ch
        rows.append(row)
    return rows


def paint(rows, colors):
    im = Image.new("RGBA", (16, 16), T)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch != ".":
                im.putpixel((x, y), rgba(colors[LETTERS.index(ch)]))
    return im


# ---------------------------------------------------------------- artifacts
def artifact_a(name):
    return paint(grid(name), PALETTES[name])


def artifact_b(name):
    """Weathered find: muted, patina on metal, cracks, chipped edge and dirt in the lower part."""
    rnd = random.Random(name)
    rows = grid(name)
    pal = PALETTES[name]
    crust = SITES[ARTIFACT_SITE[name]][3]
    metal = METAL.get(name, "")
    im = Image.new("RGBA", (16, 16), T)
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch == ".":
                continue
            c = pal[LETTERS.index(ch)]
            h, s, v = colorsys.rgb_to_hsv(*[q / 255 for q in c])
            c = clamp([q * 255 for q in colorsys.hsv_to_rgb(h, s * 0.55, v * 0.82)])
            c = mix(c, (110, 95, 75), 0.18)
            if ch in metal and ch != "o" and rnd.random() < 0.4:
                c = mix(c, (85, 140, 115), 0.6)
            im.putpixel((x, y), rgba(c))
    inside = [(x, y) for y in range(16) for x in range(16) if rows[y][x] not in ".o"]
    outline = [(x, y) for y in range(16) for x in range(16) if rows[y][x] == "o"]
    dark = rgba(mul(pal[0], 0.7))
    for _ in range(2):  # cracks
        x, y = rnd.choice(inside)
        dx, dy = rnd.choice(((1, 1), (-1, 1), (1, 0), (0, 1)))
        for _ in range(rnd.randint(2, 4)):
            if rows[y][x] in ".o":
                break
            im.putpixel((x, y), dark)
            x += dx if rnd.random() < 0.7 else 0
            y += dy if rnd.random() < 0.7 else 1
            if not (0 <= x < 16 and 0 <= y < 16):
                break
    for x, y in rnd.sample(outline, min(3, len(outline))):  # chipped edge
        im.putpixel((x, y), T)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < 16 and 0 <= ny < 16 and rows[ny][nx] not in ".o":
                im.putpixel((nx, ny), dark)
    ys = [y for _, y in inside]
    low = min(ys) + (max(ys) - min(ys)) * 0.55
    for x, y in inside:  # dirt
        if y >= low and rnd.random() < 0.3 and im.getpixel((x, y))[3]:
            im.putpixel((x, y), rgba(mix(crust, (0, 0, 0), rnd.uniform(0, 0.25))))
    return im


def stone_mask(strong):
    body = set()
    for x in range(16):
        for y in range(16):
            if strong:
                if 2 <= x <= 13 and 1 <= y <= 14 and not ((x in (2, 13)) and (y in (1, 14))):
                    body.add((x, y))
            elif (x + 0.5 - 8) ** 2 + (y + 0.5 - 8) ** 2 <= 6.3 ** 2:
                body.add((x, y))
    return body


def material(tex, body, light=1.0):
    """Fill a mask with a block texture, outlined and shaded top-left light / bottom-right dark."""
    avg = average(tex)
    im = Image.new("RGBA", (16, 16), T)
    for x, y in body:
        c = tex.getpixel((x, y))[:3]
        if (x - 1, y) not in body or (x, y - 1) not in body:
            c = mul(c, 1.15 * light)
        elif (x + 1, y) not in body or (x, y + 1) not in body:
            c = mul(c, 0.78 * light)
        else:
            c = mul(c, light)
        im.putpixel((x, y), rgba(c))
    for x in range(16):
        for y in range(16):
            if (x, y) not in body and any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), rgba(mul(avg, 0.4)))
    return im


def average(tex):
    px = [p[:3] for p in tex.convert("RGBA").get_flattened_data() if p[3]]
    return clamp([sum(p[i] for p in px) / len(px) for i in range(3)])


def engrave(im, glyph, ox, oy, glow, dim=False):
    """Glyph pixels glow, their empty neighbours get a faint tint."""
    on = {(ox + x, oy + y) for y, r in enumerate(glyph) for x, ch in enumerate(r) if ch == "#"}
    for x, y in on:
        base = im.getpixel((x, y))[:3]
        im.putpixel((x, y), rgba(mix(mul(base, 0.35), glow, 0.55 if dim else 0.95)))
    if not dim:
        for x, y in on:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                p = (x + dx, y + dy)
                if p not in on and opaque(im, *p):
                    im.putpixel(p, rgba(mix(im.getpixel(p)[:3], glow, 0.25)))
    return im


def artifact_c(name, blocks):
    site = ARTIFACT_SITE[name]
    strong = name in STRONG
    im = material(blocks[SITES[site][1]], stone_mask(strong), 0.92)
    if strong:  # inner frame
        for x in range(4, 12):
            for y in (3, 12):
                im.putpixel((x, y), rgba(mul(im.getpixel((x, y))[:3], 0.75)))
        for y in range(3, 13):
            for x in (4, 11):
                im.putpixel((x, y), rgba(mul(im.getpixel((x, y))[:3], 0.75)))
    return engrave(im, GLYPHS[name], 4, 4 if strong else 4, GLOW[name])


# ---------------------------------------------------------------- pieces
def jagged_cut(icon, seed):
    """Keep the upper-left ~60 % of an icon, break edge darkened, then centre it."""
    rnd = random.Random(seed)
    px = [(x, y) for y in range(16) for x in range(16) if icon.getpixel((x, y))[3]]
    xs, ys = [p[0] for p in px], [p[1] for p in px]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    offs = [rnd.choice((-1, 0, 0, 1)) for _ in range(40)]
    keep = {(x, y) for x, y in px if (x - cx) + (y - cy) + offs[(x * 7 + y * 3) % 40] <= 1.5}
    out = Image.new("RGBA", (16, 16), T)
    for x, y in keep:
        c = icon.getpixel((x, y))
        edge = any((x + dx, y + dy) not in keep and (x + dx, y + dy) in set(px) for dx, dy in ((1, 0), (0, 1), (1, 1)))
        out.putpixel((x, y), rgba(mul(c, 0.55)) if edge else c)
    bx = [p[0] for p in keep]
    by = [p[1] for p in keep]
    sx = round(8 - (min(bx) + max(bx) + 1) / 2)
    sy = round(8 - (min(by) + max(by) + 1) / 2)
    moved = Image.new("RGBA", (16, 16), T)
    moved.paste(out, (sx, sy), out)
    return moved


SHERD_SHAPE = [(2, 4), (6, 1), (12, 2), (14, 7), (12, 13), (6, 14), (1, 10)]


def piece_b(name):
    site = ARTIFACT_SITE[name]
    base = SHERD[site]
    mask = Image.new("L", (16, 16), 0)
    ImageDraw.Draw(mask).polygon(SHERD_SHAPE, fill=255)
    body = {(x, y) for x in range(16) for y in range(16) if mask.getpixel((x, y))}
    rnd = random.Random(name)
    tex = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            tex.putpixel((x, y), rgba(mul(base, rnd.uniform(0.92, 1.06))))
    im = material(tex, body)
    on = [(4 + x, 4 + y) for y, r in enumerate(GLYPHS[name]) for x, ch in enumerate(r) if ch == "#"]
    for x, y in on:
        if (x, y) in body:
            im.putpixel((x, y), rgba(mul(base, 0.55)))
    return im


def piece_c(name, blocks):
    site = ARTIFACT_SITE[name]
    body = {(x, y) for x in range(16) for y in range(16)
            if ((x + 0.5 - 8) / 5.2) ** 2 + ((y + 0.5 - 8.6) / 4.4) ** 2 <= 1}
    im = material(blocks[SITES[site][1]], body, 0.95)
    glow = GLOW[name]
    mark = GLYPHS[name]
    small = [(x, y) for y in range(1, 6, 2) for x in range(1, 6, 2)]  # 3x3 sample of the glyph
    for i, (gx, gy) in enumerate(small):
        if mark[gy][gx] == "#":
            px, py = 6 + i % 3, 7 + i // 3
            im.putpixel((px, py), rgba(glow))
    for p in ((5, 6), (9, 10), (10, 6)):
        if opaque(im, *p):
            im.putpixel(p, rgba(mix(im.getpixel(p)[:3], glow, 0.35)))
    return im


# ---------------------------------------------------------------- fragments
def lump_mask(seed, rx=5.4, ry=4.6, cy=8.8):
    rnd = random.Random(seed)
    bumps = [rnd.uniform(-0.6, 0.6) for _ in range(12)]
    body = set()
    for x in range(16):
        for y in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - cy
            a = math.atan2(dy, dx)
            r = 1 + bumps[int((a + math.pi) / (2 * math.pi) * 12) % 12] / 6
            if (dx / rx) ** 2 + (dy / ry) ** 2 <= r * r:
                body.add((x, y))
    return body


def fragment_a(site, blocks):
    soil, _, relic, _, _ = SITES[site]
    im = material(blocks[soil], lump_mask(site))
    for p, f in (((9, 6), 1.0), ((10, 6), 0.8), ((10, 7), 0.6)):  # relic edge poking out
        im.putpixel(p, rgba(mul(relic, f)))
    im.putpixel((6, 8), (255, 255, 230, 255))
    return im


def fragment_b(site, blocks):
    soil, _, relic, _, _ = SITES[site]
    mask = Image.new("L", (16, 16), 0)
    ImageDraw.Draw(mask).polygon(SHERD_SHAPE, fill=255)
    body = {(x, y) for x in range(16) for y in range(16) if mask.getpixel((x, y))}
    tex = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            tex.putpixel((x, y), rgba(mul(relic, 0.9 + 0.12 * ((x + y) % 3 == 0))))
    im = material(tex, body)
    rnd = random.Random(site)
    soil_tex = blocks[soil]
    for x, y in body:  # crust over the lower-left
        if x - y + rnd.choice((-1, 0, 1)) < 1:
            c = soil_tex.getpixel((x, y))[:3]
            im.putpixel((x, y), rgba(mul(c, 0.8 if (x + 1, y) not in body or (x, y + 1) not in body else 1)))
    im.putpixel((9, 4), (255, 255, 240, 255))
    return im


def iso(top, left, right, size, shade=(1.0, 0.82, 0.64)):
    """Isometric cube: top diamond plus two side faces, each a 16x16 texture."""
    s = size / 2
    out = Image.new("RGBA", (size, size), T)
    faces = [
        (top, (s, 0), (s / 16, s / 32), (-s / 16, s / 32), [(s, 0), (size, s / 2), (s, s), (0, s / 2)], shade[0]),
        (left, (0, s / 2), (s / 16, s / 32), (0, s / 16), [(0, s / 2), (s, s), (s, size), (0, size - s / 2)], shade[1]),
        (right, (s, s), (s / 16, -s / 32), (0, s / 16), [(s, s), (size, s / 2), (size, size - s / 2), (s, size)], shade[2]),
    ]
    for tex, (ox, oy), (ax, ay), (bx, by), poly, f in faces:
        det = ax * by - bx * ay
        i11, i12, i21, i22 = by / det, -bx / det, -ay / det, ax / det
        data = (i11, i12, -(i11 * ox + i12 * oy), i21, i22, -(i21 * ox + i22 * oy))
        lit = tex.convert("RGBA").point(lambda v, f=f: v * f)
        lit.putalpha(tex.getchannel("A"))
        face = lit.transform((size, size), Image.AFFINE, data, Image.NEAREST)
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).polygon(poly, fill=255)
        out.paste(face, (0, 0), Image.composite(face.getchannel("A"), mask, mask).point(lambda v: 255 if v > 128 else 0))
    return out


def fragment_c(site, blocks):
    _, stone, _, _, glow = SITES[site]
    tex = blocks[stone if site != "desert" else "sandstone"]
    small = iso(tex, tex, tex, 12)
    im = Image.new("RGBA", (16, 16), T)
    im.paste(small, (2, 3), small)
    # outline
    base = im.copy()
    for x in range(16):
        for y in range(16):
            if not base.getpixel((x, y))[3] and any(opaque(base, x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), rgba(mul(average(tex), 0.35)))
    for p in ((5, 9), (5, 10), (6, 11), (6, 12), (10, 8), (10, 9), (11, 10)):  # glowing cracks on both sides
        im.putpixel(p, rgba(glow))
    return im


# ---------------------------------------------------------------- table
def table_b(blocks):
    cut, smooth, chis = blocks["cut_sandstone"], blocks["sandstone_top"], blocks["chiseled_sandstone"]
    top = smooth.copy()
    d = ImageDraw.Draw(top)
    d.rectangle([0, 0, 15, 15], outline=rgba(mul(average(cut), 0.7)))
    d.rectangle([1, 1, 14, 14], outline=rgba(mul(average(cut), 0.9)))
    bone = [(4, 10), (5, 9), (6, 9), (7, 8), (8, 7), (9, 6), (10, 6), (11, 5)]  # fossil
    for x, y in bone:
        top.putpixel((x, y), (240, 234, 212, 255))
        top.putpixel((x, y + 1), (200, 192, 170, 255))
    for x, y in ((3, 10), (4, 11), (11, 4), (12, 5)):
        top.putpixel((x, y), (215, 208, 185, 255))
    for x in range(4, 12):
        top.putpixel((x, 13), (120, 85, 50, 255))
    for x in range(11, 13):
        top.putpixel((x, 13), (200, 120, 90, 255))
    side = cut.copy()
    d = ImageDraw.Draw(side)
    d.rectangle([2, 6, 13, 12], fill=rgba(mul(average(cut), 0.55)))
    d.rectangle([3, 7, 12, 11], fill=rgba(mul(average(cut), 0.85)))
    d.rectangle([7, 8, 8, 9], fill=(210, 170, 60, 255))
    front = chis.copy()
    d = ImageDraw.Draw(front)
    d.rectangle([2, 8, 13, 13], fill=rgba(mul(average(cut), 0.55)))
    d.rectangle([3, 9, 12, 12], fill=rgba(mul(average(cut), 0.85)))
    d.rectangle([7, 10, 8, 11], fill=(210, 170, 60, 255))
    return top, side, front, blocks["sandstone_bottom"]


def table_c(blocks):
    planks, log, gravel = blocks["spruce_planks"], blocks["stripped_spruce_log"], blocks["gravel"]
    top = gravel.point(lambda v: v * 0.8)
    top.putalpha(255)
    d = ImageDraw.Draw(top)
    for i in range(3, 14, 3):
        d.line([(i, 2), (i, 13)], fill=(215, 205, 175, 255))
        d.line([(2, i), (13, i)], fill=(215, 205, 175, 255))
    for x in range(16):
        for y in range(16):
            if x < 2 or y < 2 or x > 13 or y > 13:
                top.putpixel((x, y), log.getpixel((x, y)))
    for p, c in (((6, 7), (185, 100, 70)), ((7, 7), (165, 85, 60)), ((7, 8), (185, 100, 70)), ((10, 10), (255, 240, 180))):
        top.putpixel(p, c + (255,))
    side = planks.copy()
    d = ImageDraw.Draw(side)
    side.paste(log.crop((0, 0, 16, 3)), (0, 0))
    d.rectangle([2, 4, 13, 15], fill=(38, 28, 20, 255))
    d.rectangle([0, 4, 1, 15], fill=rgba(mul(average(log), 0.8)))
    d.rectangle([14, 4, 15, 15], fill=rgba(mul(average(log), 0.8)))
    d.line([(2, 10), (13, 10)], fill=rgba(mul(average(planks), 0.9)))
    d.rectangle([4, 7, 7, 9], fill=(170, 95, 65, 255))  # pot on the shelf
    d.rectangle([5, 6, 6, 6], fill=(150, 80, 55, 255))
    d.rectangle([9, 8, 12, 9], fill=(120, 110, 100, 255))  # sherds
    front = side.copy()
    brush = blocks["#brush"].resize((8, 8), Image.NEAREST)
    front.alpha_composite(brush, (6, 11))
    return top, side, front, planks


def contact_sheet(groups, path):
    pad, z = 6, 4
    rows = []
    for (g, style), images in groups.items():
        rows.append(images)
    w = max(len(r) for r in rows) * (16 * z + pad) + pad
    h = len(rows) * (16 * z + pad) + pad
    sheet = Image.new("RGBA", (w, h), (139, 139, 139, 255))
    for j, r in enumerate(rows):
        for i, im in enumerate(r):
            big = im.resize((im.width * z * 16 // im.width, im.height * z * 16 // im.width), Image.NEAREST)
            sheet.alpha_composite(big, (pad + i * (16 * z + pad), pad + j * (16 * z + pad)))
    sheet.save(path)


def main(jar_path, out):
    jar = zipfile.ZipFile(jar_path)

    def tex(path):
        return Image.open(io.BytesIO(jar.read(path))).convert("RGBA")

    names = {"suspicious_sand_0", "suspicious_gravel_0", "suspicious_gravel_1", "soul_sand", "end_stone", "sandstone",
             "prismarine", "terracotta", "polished_blackstone", "purpur_block", "cut_sandstone", "sandstone_top",
             "chiseled_sandstone", "sandstone_bottom", "spruce_planks", "stripped_spruce_log", "gravel"}
    blocks = {n: tex(f"assets/minecraft/textures/block/{n}.png").crop((0, 0, 16, 16)) for n in names}
    blocks["#brush"] = tex("assets/minecraft/textures/item/brush.png")

    result = {}

    def put(group, style, name, im):
        os.makedirs(f"{out}/{group}/{style}", exist_ok=True)
        im.save(f"{out}/{group}/{style}/{name}.png")
        result.setdefault((group, style), []).append(im)

    arts = list(SHAPES) + ["withered_bone"]
    arts = ["scarab_amulet", "sun_disk", "tide_shell", "drowned_crown", "pilgrim_lantern", "ancestor_chronicle",
            "withered_bone", "nether_heart", "shulker_pearl", "void_eye"]
    made = {}
    for n in arts:
        made[("A", n)] = artifact_a(n)
        made[("B", n)] = artifact_b(n)
        made[("C", n)] = artifact_c(n, blocks)
        for s in "ABC":
            put("artifact", s, n, made[(s, n)])
    for n in arts:
        for s in "ABC":  # piece style A follows each artifact style
            put("piece", "A" + s, n, jagged_cut(made[(s, n)], n))
        put("piece", "B", n, piece_b(n))
        put("piece", "C", n, piece_c(n, blocks))
    for site in SITES:
        put("fragment", "A", site, fragment_a(site, blocks))
        put("fragment", "B", site, fragment_b(site, blocks))
        put("fragment", "C", site, fragment_c(site, blocks))
    assets = sys.argv[3] if len(sys.argv) > 3 else None
    if assets:
        cur = [Image.open(f"{assets}/textures/block/archaeologist_table_{f}.png").convert("RGBA") for f in ("top", "side", "front", "bottom")]
    else:
        cur = [blocks["sandstone"]] * 4
    for style, faces in (("A", cur), ("B", table_b(blocks)), ("C", table_c(blocks))):
        top, side, front, bottom = faces
        for f, im in zip(("top", "side", "front", "bottom"), faces):
            os.makedirs(f"{out}/table/{style}", exist_ok=True)
            im.save(f"{out}/table/{style}/{f}.png")
        cube = iso(top, front, side, 128)
        cube.save(f"{out}/table/{style}/iso.png")
    contact_sheet({k: v for k, v in result.items()}, f"{out}/sheet.png")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
