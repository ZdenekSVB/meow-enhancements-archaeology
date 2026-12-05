"""Modrinth images (choice of Navrhy/kolo3.html: gallery U "like in game", description in catalog style S).

Usage: python tools/art/gallery.py <minecraft-client.jar> <mod root>
Writes Vydani/Modrinth/galerie/hra-*.png (gallery) and katalog-*.png (pictures in the description).
"""
import json
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import artifacts as A  # noqa: E402
import round2 as R  # noqa: E402
import round3 as G  # noqa: E402
from texture_variants import iso  # noqa: E402

T = (0, 0, 0, 0)
W, H = G.W, G.H
WHITE, GRAY, GOLD = G.WHITE, G.GRAY, G.GOLD
DARK = (64, 64, 64)
AQUA, BLUE, YELLOW, PURPLE = (85, 255, 255), (85, 85, 255), (255, 255, 85), (255, 85, 255)
BRUSHES = [("mc:brush", "Brush", "Vanilla"), ("golden_brush", "Golden Brush", "2x faster, wears out quickly"),
           ("diamond_brush", "Diamond Brush", "Much more durable"), ("emerald_brush", "Emerald Brush", "+3 Luck: rarer finds"),
           ("netherite_brush", "Netherite Brush", "Nether and End sites")]


def art(n, t=0.3):
    return A.draw(n, t)


def backdrop(c, block, f=0.45, blur=3):
    return G.tiled(c.block(block), 4, f).filter(ImageFilter.GaussianBlur(blur))


def tooltip(im, font, xy, lines, k=2):
    tw = max(font.width(t, k) for t, _ in lines) + 8 * k
    th = len(lines) * 11 * k + 5 * k
    x, y = xy
    d = ImageDraw.Draw(im)
    d.rectangle([x, y, x + tw, y + th], fill=(16, 0, 16, 240))
    d.rectangle([x + k, y + k, x + tw - k, y + th - k], outline=(80, 0, 255), width=k)
    for i, (t, col) in enumerate(lines):
        font.draw(im, (x + 4 * k, y + 4 * k + i * 11 * k), t, k, col)
    return tw, th


def caption(im, font, text, sub=None):
    font.draw(im, (32, H - (86 if sub else 56)), text, 4, WHITE)
    if sub:
        font.draw(im, (34, H - 40), sub, 2, GRAY)


# ---------------------------------------------------------------- U: like in game (gallery)
def u_table(c, font):
    im = G.gallery_ui(c, font)
    return im


def u_creative(c, font):
    im = backdrop(c, "sandstone_top", 0.5)
    panel = c.vanilla("gui/container/creative_inventory/tab_items").crop((0, 0, 195, 136))
    k = 3
    px, py = 40, 70
    im.alpha_composite(G.big(panel, k), (px, py))
    font.draw(im, (px + 8 * k, py + 6 * k), "Archaeology", k, DARK, shadow=False)
    tab = c.vanilla("gui/sprites/container/creative_inventory/tab_top_selected_1")
    im.alpha_composite(G.big(tab, k), (px, py - 28 * k + 2 * k))
    im.alpha_composite(G.big(art("sun_disk"), k), (px + 5 * k, py - 28 * k + 10 * k))
    table_icon = iso(c.mod_block("archaeologist_table_top"), c.mod_block("archaeologist_table_front"),
                     c.mod_block("archaeologist_table_side"), 16)
    soul = c.mod_block("suspicious_soul_sand_0")
    end = c.mod_block("suspicious_end_stone_0")
    items = [table_icon, iso(soul, soul, soul, 16), iso(end, end, end, 16)]
    items += [c.item(b) for b, _, _ in BRUSHES[1:]]
    items += [c.item(f"{s}_encrusted_fragment") for s in G.SITES]
    for n in A.NAMES:
        items += [c.item(f"{n}_piece"), art(n)]
    for i, icon in enumerate(items[:45]):
        im.alpha_composite(G.big(icon, k), (px + (9 + (i % 9) * 18) * k, py + (18 + (i // 9) * 18) * k))
    tooltip(im, font, (px + 195 * k + 20, py + 40),
            [("Void Eye", PURPLE), ("Right click: teleports you", GRAY), ("where you look", GRAY), ("Strong artifact - End", BLUE)])
    font.draw(im, (px + 195 * k + 20, py + 300), "Everything in", 3, WHITE)
    font.draw(im, (px + 195 * k + 20, py + 330), "one creative tab", 3, WHITE)
    return im


def u_advancements(c, font):
    im = backdrop(c, "suspicious_sand_0", 0.4)
    window = c.vanilla("gui/advancements/window").crop((0, 0, 252, 140))
    k = 3
    px, py = (W - 252 * k) // 2, 40
    inner = Image.new("RGBA", (234, 113))
    bg = c.vanilla("block/suspicious_sand_0").crop((0, 0, 16, 16))
    for y in range(0, 113, 16):
        for x in range(0, 234, 16):
            inner.paste(bg, (x, y))
    d = ImageDraw.Draw(inner)
    # tree: root at column 0, site branches in rows, nodes every 30 px
    rows = ["desert", "ocean", "trail", "nether", "end"]
    weak = dict(zip(rows, G.WEAK))
    strong = dict(zip(rows, G.STRONG))
    ox, oy, cw, rh = 4, 4, 44, 27
    pos = {"root": (ox, oy + 2 * rh)}
    for r, s in enumerate(rows):
        pos[f"{s}_f"] = (ox + cw, oy + r * rh)
        pos[f"{s}_w"] = (ox + 2 * cw, oy + r * rh)
        pos[f"{s}_s"] = (ox + 3 * cw, oy + r * rh)
    pos["curator"] = (ox + 4 * cw, oy + 2 * rh)
    edges = [("root", f"{s}_f") for s in rows] + [(f"{s}_f", f"{s}_w") for s in rows] + \
            [(f"{s}_w", f"{s}_s") for s in rows] + [("trail_s", "curator")]
    for a, b in edges:
        (ax, ay), (bx, by) = pos[a], pos[b]
        mx = ax + 26 + (bx - ax - 26) // 2
        for col, wdt in (((0, 0, 0), 3), ((255, 255, 255), 1)):
            d.line([(ax + 26, ay + 13), (mx, ay + 13), (mx, by + 13), (bx, by + 13)], fill=col, width=wdt)
    done = {"root", "desert_f", "desert_w", "desert_s", "ocean_f", "ocean_w", "trail_f", "nether_f"}
    frames = {}
    for f in ("task", "goal", "challenge"):
        for st in ("obtained", "unobtained"):
            frames[f, st] = c.vanilla(f"gui/sprites/advancements/{f}_frame_{st}")
    icons = {"root": iso(c.mod_block("archaeologist_table_top"), c.mod_block("archaeologist_table_front"),
                         c.mod_block("archaeologist_table_side"), 16), "curator": art("void_eye")}
    kinds = {"curator": "challenge"}
    for s in rows:
        icons[f"{s}_f"] = c.item(f"{s}_encrusted_fragment")
        icons[f"{s}_w"] = art(weak[s])
        icons[f"{s}_s"] = art(strong[s])
        kinds[f"{s}_s"] = "goal"
    for node, (x, y) in pos.items():
        inner.alpha_composite(frames[kinds.get(node, "task"), "obtained" if node in done else "unobtained"], (x, y))
        inner.alpha_composite(icons[node], (x + 5, y + 5))
    win = window.copy()
    win.paste(inner, (9, 18))
    big = G.big(win, k)
    im.alpha_composite(big, (px, py))
    font.draw(im, (px + 8 * k, py + 6 * k), "Relic Collection", k, DARK, shadow=False)
    tx, ty = px + (9 + pos["ocean_s"][0] + 26) * k + 6, py + (18 + pos["ocean_s"][1]) * k
    tooltip(im, font, (tx, ty), [("Drowned Crown", WHITE), ("Assemble this strong artifact", GRAY), ("from 9 pieces", GRAY)])
    caption(im, font, "17 advancements in their own tab")
    return im


def u_brushes(c, font):
    im = Image.new("RGBA", (W, H))
    soul = c.block("soul_sand")
    ground = G.tiled(soul, 6, 0.55).filter(ImageFilter.GaussianBlur(2))
    sky = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(sky)
    for y in range(H):
        d.line([(0, y), (W, y)], fill=R.mix((70, 130, 140), (30, 60, 70), y / H) + (255,))
    im.alpha_composite(sky)
    im.alpha_composite(ground.crop((0, 0, W, H // 2)), (0, H // 2))
    tex = c.mod_block("suspicious_soul_sand_2")
    for x, y, s in ((140, 190, 200), (380, 250, 150), (640, 170, 220)):
        im.alpha_composite(iso(tex, tex, tex, s), (x, y))
    msg = "Only a Netherite Brush can uncover this"
    font.draw(im, ((W - font.width(msg, 3)) // 2, H - 150), msg, 3, WHITE)
    hotbar = c.vanilla("gui/sprites/hud/hotbar")
    sel = c.vanilla("gui/sprites/hud/hotbar_selection")
    k = 3
    hx, hy = (W - 182 * k) // 2, H - 22 * k - 16
    im.alpha_composite(G.big(hotbar, k), (hx, hy))
    for i, (b, _, _) in enumerate(BRUSHES):
        im.alpha_composite(G.big(c.item(b), k), (hx + (3 + i * 20) * k, hy + 3 * k))
    im.alpha_composite(G.big(sel, k), (hx - k + 4 * 20 * k, hy - k))
    tooltip(im, font, (40, 40), [("Netherite Brush", WHITE), ("Fire resistant, very durable", GRAY),
                                 ("The only brush for Nether", GRAY), ("and End dig sites", GRAY)])
    return im


# ---------------------------------------------------------------- S: catalog style (description)
def plate(c, h=H):
    im = G.tiled(c.block("sandstone_top"), 4, 0.33)
    return im.crop((0, 0, W, h))


def s_banner(c, font):
    im = plate(c, 320)
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, W - 1, 319], outline=(120, 100, 60), width=4)
    font.draw(im, (48, 42), "Meow Enhancements", 3, GRAY)
    font.draw(im, (44, 80), "Archaeology", 8, GOLD)
    font.draw(im, (48, 160), "Better brushes, rare finds, ten artifacts", 2, WHITE)
    font.draw(im, (48, 184), "and dig sites in the Nether and the End", 2, WHITE)
    for i, n in enumerate(["sun_disk", "drowned_crown", "ancestor_chronicle", "nether_heart", "void_eye"]):
        im.alpha_composite(G.big(art(n), 5), (48 + i * 96, 220))
    tex = c.block("suspicious_sand_0")
    im.alpha_composite(iso(c.mod_block("archaeologist_table_top"), c.mod_block("archaeologist_table_front"),
                           c.mod_block("archaeologist_table_side"), 192), (730, 40))
    im.alpha_composite(iso(tex, tex, tex, 96), (640, 190))
    im.alpha_composite(G.big(c.item("mc:brush"), 5), (600, 110))
    return im


def s_brushes(c, font):
    im = plate(c, 300)
    font.draw(im, (40, 26), "Four new brushes", 4, GOLD)
    for i, (b, name, what) in enumerate(BRUSHES):
        x = 40 + i * 182
        G.slot(im, x + 37, 86, 108)
        im.alpha_composite(G.big(c.item(b), 6), (x + 43, 92))
        font.draw(im, (x + 91 - font.width(name, 2) // 2, 206), name, 2, WHITE if i else GRAY)
        lines, cur = [], ""
        for w in what.split():
            if cur and font.width(cur + " " + w, 2) > 170:
                lines.append(cur)
                cur = w
            else:
                cur = (cur + " " + w).strip()
        lines.append(cur)
        for j, line in enumerate(lines):
            font.draw(im, (x + 91 - font.width(line, 2) // 2, 232 + j * 20), line, 2, (150, 150, 150))
    return im


def s_sites(c, font):
    im = plate(c, 360)
    font.draw(im, (40, 26), "Five dig sites", 4, GOLD)
    sites = [("Desert", "suspicious_sand_0", "desert", "Any brush"), ("Ocean", "suspicious_gravel_0", "ocean", "Any brush"),
             ("Trail Ruins", "suspicious_gravel_0", "trail", "Any brush"),
             ("Nether", "mod:suspicious_soul_sand_0", "nether", "Netherite only"),
             ("End", "mod:suspicious_end_stone_0", "end", "Netherite only")]
    for i, (name, block, site, brush) in enumerate(sites):
        x = 40 + i * 182
        tex = c.mod_block(block[4:]) if block.startswith("mod:") else c.block(block)
        im.alpha_composite(iso(tex, tex, tex, 112), (x + 35, 82))
        im.alpha_composite(G.big(c.item(f"{site}_encrusted_fragment"), 3), (x + 118, 170))
        font.draw(im, (x + 91 - font.width(name, 2) // 2, 236), name, 2, WHITE)
        col = (255, 170, 0) if "Netherite" in brush else (150, 150, 150)
        font.draw(im, (x + 91 - font.width(brush, 2) // 2, 262), brush, 2, col)
        w, s = G.WEAK[i], G.STRONG[i]
        im.alpha_composite(G.big(art(w), 2), (x + 55, 296))
        im.alpha_composite(G.big(art(s), 2), (x + 95, 296))
    return im


def s_workflow(c, font):
    im = plate(c, 260)
    font.draw(im, (40, 26), "Dig, clean, rebuild", 4, GOLD)
    k = 5
    steps = [c.item("ocean_encrusted_fragment"), c.item("diamond_brush"), c.item("drowned_crown_piece"), art("drowned_crown")]
    labels = ["Encrusted fragment", "Clean at the table", "4 or 9 pieces", "Artifact"]
    for i, (icon, label) in enumerate(zip(steps, labels)):
        x = 130 + i * 220
        G.slot(im, x, 90, 96)
        im.alpha_composite(G.big(icon, k), (x + 8, 98))
        font.draw(im, (x + 48 - font.width(label, 2) // 2, 200), label, 2, WHITE)
        if i < 3:
            d = ImageDraw.Draw(im)
            d.polygon([(x + 130, 128), (x + 180, 128), (x + 180, 116), (x + 200, 138), (x + 180, 160), (x + 180, 148), (x + 130, 148)],
                      fill=(198, 198, 198))
    return im


def s_artifacts(c, font):
    return G.gallery_catalog(c, font)


def main(jar_path, root):
    c = G.Ctx(jar_path, root)
    font = G.Font(c)
    out = f"{root}/Vydani/Modrinth/galerie"
    os.makedirs(out, exist_ok=True)
    made = []
    for name, fn in (("hra-1-dilna", u_table), ("hra-2-zalozka", u_creative), ("hra-3-achievementy", u_advancements),
                     ("hra-4-nether", u_brushes), ("katalog-0-banner", s_banner), ("katalog-1-stetce", s_brushes),
                     ("katalog-2-naleziste", s_sites), ("katalog-3-postup", s_workflow), ("katalog-4-artefakty", s_artifacts)):
        fn(c, font).convert("RGB").save(f"{out}/{name}.png")
        made.append(name)
    print(json.dumps(made))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
