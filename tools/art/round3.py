"""Round 3 of design picks (Navrhy/kolo3.html): ocean vs trail fragments, the advancement tree, gallery images.

Usage: python tools/art/round3.py <minecraft-client.jar> <mod root>
Writes Navrhy/kolo3.html (self-contained) and the gallery samples to Navrhy/galerie/.
"""
import base64
import io
import json
import os
import sys
import zipfile

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import artifacts as A  # noqa: E402
import round2 as R  # noqa: E402
from texture_variants import iso  # noqa: E402

T = (0, 0, 0, 0)
ARTS = A.NAMES
WEAK = ["scarab_amulet", "tide_shell", "pilgrim_lantern", "withered_bone", "shulker_pearl"]
STRONG = ["sun_disk", "drowned_crown", "ancestor_chronicle", "nether_heart", "void_eye"]
SITES = ["desert", "ocean", "trail", "nether", "end"]


class Ctx:
    def __init__(self, jar_path, root):
        self.jar = zipfile.ZipFile(jar_path)
        self.root = root
        self.assets = f"{root}/src/main/resources/assets/meow_archaeology"
        self.lang = json.load(open(f"{self.assets}/lang/en_us.json", encoding="utf-8"))

    def vanilla(self, path):
        return Image.open(io.BytesIO(self.jar.read(f"assets/minecraft/textures/{path}.png"))).convert("RGBA")

    def block(self, name):
        return self.vanilla(f"block/{name}").crop((0, 0, 16, 16))

    def item(self, name):
        if name.startswith("mc:"):
            return self.vanilla(f"item/{name[3:]}").crop((0, 0, 16, 16))
        return Image.open(f"{self.assets}/textures/item/{name}.png").convert("RGBA").crop((0, 0, 16, 16))

    def mod_block(self, name):
        return Image.open(f"{self.assets}/textures/block/{name}.png").convert("RGBA")


def uri(im):
    b = io.BytesIO()
    im.save(b, "PNG")
    return "data:image/png;base64," + base64.b64encode(b.getvalue()).decode()


def big(im, k):
    return im.resize((im.width * k, im.height * k), Image.NEAREST)


# ---------------------------------------------------------------- D: telling the ocean and trail fragments apart
def tint(tex, f):
    out = tex.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            px[x, y] = (min(255, int(r * f[0])), min(255, int(g * f[1])), min(255, int(b * f[2])), a)
    return out


def blend(a, b, t):
    return Image.blend(a.convert("RGBA"), b.convert("RGBA"), t)


def corner(site, top, left, right, extra=None):
    """Fragment L (broken corner of the suspicious block) with any faces, plus an optional overlay drawer."""
    im = Image.new("RGBA", (16, 16), T)
    im.alpha_composite(iso(top, left, right, 14), (1, 1))
    d = ImageDraw.Draw(im)
    d.polygon([(9, 0), (16, 0), (16, 8), (13, 7), (11, 4), (9, 3)], fill=T)
    inner = R.mul(R.darkest(top), 0.9)
    for x, y in ((10, 4), (11, 5), (12, 6), (12, 7), (10, 3)):
        if im.getpixel((x, y))[3]:
            im.putpixel((x, y), inner + (255,))
    R.relic_bit(im, site, (10, 5), ((0, 0), (1, 0), (1, 1)))
    if extra:
        extra(im)
    mask = {(x, y) for x in range(16) for y in range(16) if im.getpixel((x, y))[3]}
    return R.outline(im, mask, R.mul(R.darkest(top), 0.5), R.mul(R.darkest(top), 0.75))


def put(im, pts, color):
    for x, y in pts:
        if 0 <= x < 16 and 0 <= y < 16:
            im.putpixel((x, y), color + (255,))


def fragments(c):
    gravel2, gravel1 = c.block("suspicious_gravel_2"), c.block("suspicious_gravel_1")
    out = {"now": {s: c.item(f"{s}_encrusted_fragment") for s in SITES}}

    # P: wet vs dry - the same block soaked dark blue-green, or dusty and warm with coarse dirt
    wet = tint(gravel2, (0.72, 0.86, 1.0))
    dry = blend(tint(gravel1, (1.12, 0.98, 0.82)), c.block("coarse_dirt"), 0.35)

    def shine(im):
        put(im, [(4, 4), (5, 4), (3, 9)], (200, 230, 240))
        put(im, [(6, 5)], (150, 190, 205))

    out["P"] = {"ocean": corner("ocean", wet, wet, wet, shine), "trail": corner("trail", dry, dry, dry)}

    # Q: growth - kelp and a bit of coral on the ocean one, grass and roots on the trail one
    def kelp(im):
        green = [(54, 92, 34), (77, 130, 46), (104, 160, 58)]
        put(im, [(3, 5), (3, 4), (2, 3), (2, 2), (3, 1), (3, 0)], green[1])
        put(im, [(4, 4), (3, 2)], green[2])
        put(im, [(5, 3), (5, 2), (6, 1)], green[0])
        put(im, [(7, 4), (8, 4)], (220, 90, 120))
        put(im, [(7, 3)], (245, 140, 160))

    def grass(im):
        put(im, [(3, 4), (4, 3), (4, 2), (5, 4), (6, 3), (6, 2), (7, 1)], (95, 150, 55))
        put(im, [(5, 3), (7, 2)], (130, 185, 75))
        put(im, [(2, 11), (2, 12), (3, 13), (6, 14), (6, 15)], (92, 64, 40))

    out["Q"] = {"ocean": corner("ocean", gravel2, gravel2, gravel2, kelp), "trail": corner("trail", gravel1, gravel1, gravel1, grass)}

    # R: a piece of the ruin itself - mossy stone bricks under the ocean gravel, terracotta under the trail gravel
    out["R"] = {"ocean": corner("ocean", gravel2, c.block("mossy_stone_bricks"), gravel2),
                "trail": corner("trail", gravel1, c.block("terracotta"), gravel1)}
    return out


# ---------------------------------------------------------------- C: advancement trees
def advancements():
    """Nodes: (id, parent, icon, frame, czech title, english title, how). Icons: mod item, 'mc:' vanilla item, 'blk:' mod block."""
    common_start = [
        ("root", None, "mc:brush", "task", "Archeologie", "Archaeology", "Získej jakýkoli štětec"),
        ("better_brush", "root", "golden_brush", "task", "Lepší štětec", "A Finer Brush", "Vyrob zlatý, diamantový nebo smaragdový štětec"),
        ("treasure", "better_brush", "mc:totem_of_undying", "goal", "Poklad pod pískem", "Buried Treasure", "Vykopej vzácný vanilla poklad"),
        ("table", "root", "blk:archaeologist_table", "task", "Dílna archeologa", "The Workbench", "Postav dílnu archeologa"),
        ("fragment", "table", "desert_encrusted_fragment", "task", "Něco tam je", "Something in There", "Vykopej zanesený úlomek"),
        ("piece", "fragment", "sun_disk_piece", "task", "Kousek historie", "A Piece of History", "Vyčisti úlomek na kus artefaktu"),
    ]
    a = common_start + [
        ("weak", "piece", "scarab_amulet", "task", "Slabší kouzlo", "Minor Relic", "Slož slabý artefakt (4 kusy)"),
        ("strong", "weak", "sun_disk", "goal", "Mocný artefakt", "Major Relic", "Slož silný artefakt (9 kusů)"),
        ("all", "strong", "void_eye", "challenge", "Muzeum", "Curator", "Slož všech 10 artefaktů"),
        ("netherite", "better_brush", "netherite_brush", "task", "Za hranice světa", "Beyond the Overworld", "Vylepši štětec na netheritový"),
        ("nether_site", "netherite", "blk:suspicious_soul_sand_0", "goal", "Popel minulosti", "Ashes of the Past", "Odkryj naleziště v Netheru"),
        ("end_site", "nether_site", "blk:suspicious_end_stone_0", "goal", "Na konci světa", "At the World's End", "Odkryj naleziště v Endu"),
    ]
    b = [
        ("vanilla", None, "mc:brush", "task", "Úcta k pozůstatkům (vanilla)", "Respecting the Remnants", "Vanilla úspěch v Dobrodružství"),
        ("better_brush", "vanilla", "golden_brush", "task", "Lepší štětec", "A Finer Brush", "Vyrob lepší štětec"),
        ("piece", "vanilla", "sun_disk_piece", "task", "Kousek historie", "A Piece of History", "Vyčisti úlomek na kus artefaktu"),
        ("strong", "piece", "sun_disk", "goal", "Mocný artefakt", "Major Relic", "Slož silný artefakt"),
        ("beyond", "better_brush", "blk:suspicious_soul_sand_0", "goal", "Za hranice světa", "Beyond the Overworld", "Odkryj naleziště v Netheru nebo Endu"),
    ]
    site_icon = {"desert": ("desert_encrusted_fragment", "Poušť"), "ocean": ("ocean_encrusted_fragment", "Oceán"),
                 "trail": ("trail_encrusted_fragment", "Stezka"), "nether": ("nether_encrusted_fragment", "Nether"),
                 "end": ("end_encrusted_fragment", "End")}
    cc = [("root", None, "blk:archaeologist_table", "task", "Sbírka artefaktů", "Relic Collection", "Postav dílnu archeologa")]
    for s, w, st in zip(SITES, WEAK, STRONG):
        icon, cz = site_icon[s]
        cc += [(f"{s}_f", "root", icon, "task", f"{cz}: úlomek", f"{s.title()} Dig", f"Vykopej úlomek: {cz}"),
               (f"{s}_w", f"{s}_f", w, "task", f"{cz}: slabý", "", "Slož slabý artefakt odtud"),
               (f"{s}_s", f"{s}_w", st, "goal", f"{cz}: silný", "", "Slož silný artefakt odtud")]
    cc.append(("all", "trail_s", "void_eye", "challenge", "Muzeum", "Curator", "Všech 10 artefaktů"))
    return {"A": (a, "block/sandstone_top"), "B": (b, "gui/advancements/backgrounds/adventure"), "C": (cc, "block/suspicious_sand_0")}


def layout(nodes):
    """Vanilla-like tree layout: depth to the right, leaves stacked down."""
    kids = {}
    for n in nodes:
        kids.setdefault(n[1], []).append(n[0])
    pos, row = {}, [0]

    def walk(nid, depth):
        ch = kids.get(nid, [])
        if not ch:
            pos[nid] = (depth, row[0])
            row[0] += 1
            return pos[nid][1]
        ys = [walk(c, depth + 1) for c in ch]
        pos[nid] = (depth, ys[0])
        return ys[0]

    for r in kids[None]:
        walk(r, 0)
    return pos


def tree_icons(c, nodes):
    out = {}
    for n in nodes:
        icon = n[2]
        if icon.startswith("blk:"):
            name = icon[4:]
            if name == "archaeologist_table":
                im = iso(c.mod_block("archaeologist_table_top"), c.mod_block("archaeologist_table_front"),
                         c.mod_block("archaeologist_table_side"), 16)
            else:
                tex = c.mod_block(name)
                im = iso(tex, tex, tex, 16)
        else:
            im = c.item(icon)
        out[icon] = uri(im)
    return out


# ---------------------------------------------------------------- E: gallery images (960x540)
class Font:
    """Minecraft's own ascii.png bitmap font."""

    def __init__(self, c):
        self.sheet = c.vanilla("font/ascii")
        self.widths = {}
        for code in range(256):
            cx, cy = (code % 16) * 8, (code // 16) * 8
            w = 0
            for x in range(8):
                if any(self.sheet.getpixel((cx + x, cy + y))[3] for y in range(8)):
                    w = x + 1
            self.widths[code] = w

    def width(self, text, k):
        return sum((4 if ch == " " else self.widths.get(ord(ch), 5) + 1) * k for ch in text)

    def draw(self, im, xy, text, k, color, shadow=True):
        x, y = xy
        for ch in text:
            code = ord(ch)
            if ch == " " or code > 255:
                x += 4 * k
                continue
            glyph = self.sheet.crop(((code % 16) * 8, (code // 16) * 8, (code % 16) * 8 + 8, (code // 16) * 8 + 8))
            mask = big(glyph, k).getchannel("A")
            if shadow:
                sh = tuple(v // 4 for v in color)
                im.paste(Image.new("RGBA", mask.size, sh + (255,)), (x + k, y + k), mask)
            im.paste(Image.new("RGBA", mask.size, color + (255,)), (x, y), mask)
            x += (self.widths[code] + 1) * k


W, H = 960, 540
GOLD = (252, 220, 90)
WHITE = (255, 255, 255)
GRAY = (170, 170, 170)


def tiled(tex, k, f=1.0):
    t = tint(big(tex, k), (f, f, f))
    out = Image.new("RGBA", (W, H))
    for y in range(0, H, t.height):
        for x in range(0, W, t.width):
            out.paste(t, (x, y))
    return out


def slot(im, x, y, size):
    d = ImageDraw.Draw(im)
    d.rectangle([x, y, x + size - 1, y + size - 1], fill=(139, 139, 139))
    b = max(2, size // 18)
    d.rectangle([x, y, x + size - 1, y + b - 1], fill=(55, 55, 55))
    d.rectangle([x, y, x + b - 1, y + size - 1], fill=(55, 55, 55))
    d.rectangle([x, y + size - b, x + size - 1, y + size - 1], fill=(255, 255, 255))
    d.rectangle([x + size - b, y, x + size - 1, y + size - 1], fill=(255, 255, 255))


def gallery_catalog(c, font):
    im = tiled(c.block("sandstone_top"), 4, 0.33)
    font.draw(im, (40, 30), "Ten Artifacts", 4, GOLD)
    font.draw(im, (40, 72), "Weak (4 pieces) and strong (9 pieces), one pair per dig site", 2, GRAY)
    for row, group in enumerate((WEAK, STRONG)):
        for i, n in enumerate(group):
            x, y = 40 + i * 182, 130 + row * 200
            slot(im, x + 37, y, 108)
            im.alpha_composite(big(A.draw(n, 0.3), 6), (x + 43, y + 6))
            name = c.lang[f"item.meow_archaeology.{n}"]
            lines = [name] if font.width(name, 2) <= 172 else name.rsplit(" ", 1)
            for j, line in enumerate(lines):
                font.draw(im, (x + 91 - font.width(line, 2) // 2, y + 118 + j * 20), line, 2, WHITE)
            site = SITES[i].title() if SITES[i] != "trail" else "Trail Ruins"
            font.draw(im, (x + 91 - font.width(site, 2) // 2, y + 120 + len(lines) * 20), site, 2, (150, 150, 150))
    return im


def gallery_diorama(c, font):
    im = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(im)
    for y in range(H):  # desert sky
        t = y / H
        d.line([(0, y), (W, y)], fill=R.mix((120, 170, 225), (238, 214, 160), t) + (255,))
    sand, susp = c.block("sand"), c.block("suspicious_sand_0")
    size = 96
    cubes = []
    for gy in range(5):
        for gx in range(8):
            tex = susp if (gx, gy) in ((2, 1), (5, 2), (3, 3)) else sand
            cubes.append((gx, gy, 0, tex, tex, tex))
    cubes.append((4, 1, 1, c.mod_block("archaeologist_table_top"), c.mod_block("archaeologist_table_front"),
                  c.mod_block("archaeologist_table_side")))
    ox, oy = W // 2 - size // 2, 150
    for gx, gy, gz, top, left, right in sorted(cubes, key=lambda q: (q[0] + q[1], q[2])):
        cube = iso(top, left, right, size)
        x = ox + (gx - gy) * size // 2 - 120
        y = oy + (gx + gy) * size // 4 - gz * size // 2
        im.alpha_composite(cube, (x, y))
    floating = [("sun_disk", 150, 70), ("scarab_amulet", 300, 40), ("drowned_crown", 640, 50), ("void_eye", 790, 90)]
    for n, x, y in floating:
        shadow = Image.new("RGBA", (96, 30), T)
        ImageDraw.Draw(shadow).ellipse([10, 5, 86, 25], fill=(0, 0, 0, 70))
        im.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(4)), (x, y + 150))
        im.alpha_composite(big(A.draw(n, 0.3), 6), (x, y))
    font.draw(im, (40, H - 70), "Dig. Clean. Rebuild.", 4, WHITE)
    return im


def gallery_ui(c, font):
    im = tiled(c.block("sandstone"), 4, 0.45).filter(ImageFilter.GaussianBlur(3))
    gui = Image.open(f"{c.assets}/textures/gui/container/archaeologist_table.png").convert("RGBA").crop((0, 0, 176, 166))
    k = 3
    panel = big(gui, k)
    px, py = 30, (H - panel.height) // 2
    im.alpha_composite(panel, (px, py))

    def at(icon, x, y, ghost=False):
        ic = big(icon, k)
        if ghost:
            ic = Image.blend(Image.new("RGBA", ic.size, T), ic, 0.4)
        im.alpha_composite(ic, (px + x * k, py + y * k))

    at(c.item("ocean_encrusted_fragment"), 8, 17)
    at(c.item("diamond_brush"), 8, 53)
    for i in range(9):
        at(c.item("drowned_crown_piece"), 56 + (i % 3) * 18, 17 + (i // 3) * 18, ghost=i >= 7)
    at(A.draw("drowned_crown", 0.3), 146, 35, ghost=True)

    # vanilla-like tooltip on the right
    lines = [(c.lang["item.meow_archaeology.drowned_crown"], (85, 255, 255)),
             ("Right click: two drowned fight", GRAY), ("for you for 30 seconds", GRAY),
             ("Recharges twice as fast at sea", (85, 85, 255))]
    tk = 2
    tw = max(font.width(t, tk) for t, _ in lines) + 8 * tk
    th = len(lines) * 11 * tk + 6 * tk
    tx, ty = px + panel.width + 24, py + 60
    d = ImageDraw.Draw(im)
    d.rectangle([tx, ty, tx + tw, ty + th], fill=(16, 0, 16, 240))
    d.rectangle([tx + tk, ty + tk, tx + tw - tk, ty + th - tk], outline=(80, 0, 255), width=tk)
    for i, (t, col) in enumerate(lines):
        font.draw(im, (tx + 4 * tk, ty + 4 * tk + i * 11 * tk), t, tk, col)
    font.draw(im, (tx, py + panel.height - 60), "7 of 9 pieces", 3, WHITE)
    font.draw(im, (tx, py + panel.height - 24), "Clean fragments, then rebuild", 2, GRAY)
    return im


# ---------------------------------------------------------------- page
def main(jar_path, root):
    c = Ctx(jar_path, root)
    font = Font(c)
    frags = fragments(c)
    trees = advancements()
    frames = {f: uri(c.vanilla(f"gui/sprites/advancements/{f}_frame_obtained")) for f in ("task", "goal", "challenge")}
    tdata = {}
    for key, (nodes, bg) in trees.items():
        tdata[key] = {"nodes": [list(n) for n in nodes], "pos": layout(nodes), "icons": tree_icons(c, nodes),
                      "bg": uri(c.vanilla(bg).crop((0, 0, 16, 16)))}
    os.makedirs(f"{root}/Navrhy/galerie", exist_ok=True)
    gallery = {}
    for key, fn in (("S", gallery_catalog), ("T", gallery_diorama), ("U", gallery_ui)):
        img = fn(c, font)
        img.convert("RGB").save(f"{root}/Navrhy/galerie/ukazka-{key}.png")
        gallery[key] = uri(img.convert("RGB"))
    data = {"frag": {k: {s: uri(im) for s, im in v.items()} for k, v in frags.items()}, "frames": frames, "trees": tdata,
            "gallery": gallery}
    html = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "kolo3_template.html"), encoding="utf-8").read()
    with open(f"{root}/Navrhy/kolo3.html", "w", encoding="utf-8", newline="\n") as f:
        f.write(html.replace("/*DATA*/", json.dumps(data)))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
