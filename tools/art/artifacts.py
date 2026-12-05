"""Artifact item art (style A, round 2): lit relief shapes with vanilla-like ramps.

draw(name, t) returns a 16x16 RGBA image; t in [0, 1) is the animation phase (0 = still frame).
"""
import math

from relief import (Layer, ellipsoid, mirror, pillow, render, ring, sd_capsule, sd_circle, sd_ellipse, sd_poly,
                    seg_dist, sphere)

# Ramps dark -> light. Taken from vanilla item textures where one fits.
GOLD = [(117, 40, 2), (178, 100, 17), (220, 150, 19), (233, 177, 21), (250, 214, 74), (255, 245, 150)]
LAPIS = [(5, 36, 99), (18, 64, 139), (28, 83, 168), (52, 94, 195), (90, 130, 226), (150, 180, 245)]
RUBY = [(52, 6, 5), (114, 0, 0), (170, 15, 1), (220, 40, 30), (255, 110, 90), (255, 200, 190)]
SHELL = [(96, 62, 58), (150, 96, 88), (198, 140, 128), (228, 186, 172), (245, 220, 208), (255, 244, 236)]
PEARL = [(110, 112, 128), (165, 168, 182), (210, 212, 222), (236, 238, 244), (255, 255, 255)]
PRISMARINE = [(40, 84, 74), (51, 105, 91), (67, 128, 110), (85, 154, 138), (124, 179, 164), (164, 209, 194)]
SEA = [(8, 32, 84), (13, 72, 95), (15, 88, 117), (29, 109, 141), (31, 150, 177), (29, 194, 209), (160, 240, 240)]
BRONZE = [(48, 30, 20), (84, 52, 32), (122, 78, 44), (160, 108, 60), (196, 146, 88), (226, 190, 130)]
FLAME = [(149, 51, 0), (205, 86, 0), (251, 140, 0), (255, 203, 0), (255, 240, 120), (255, 255, 215)]
LEATHER = [(49, 25, 10), (75, 38, 16), (104, 54, 24), (132, 72, 34), (160, 94, 48), (190, 122, 70)]
PAPER = [(135, 128, 112), (190, 182, 160), (222, 214, 190), (240, 234, 214), (252, 250, 236)]
ASH = [(28, 24, 26), (52, 46, 46), (78, 72, 70), (105, 99, 94), (140, 134, 124), (175, 170, 158)]
SOUL = [(10, 80, 96), (0, 146, 149), (41, 223, 235), (170, 250, 250)]
CRIMSON = [(46, 6, 12), (86, 14, 24), (128, 22, 36), (170, 34, 48), (204, 64, 72), (236, 120, 118)]
LAVA = [(160, 40, 0), (230, 100, 0), (255, 160, 20), (255, 220, 80), (255, 250, 190)]
SHULKER = [(52, 30, 64), (67, 38, 80), (108, 72, 107), (132, 82, 137), (151, 105, 151), (180, 140, 178)]
LAVENDER = [(70, 48, 96), (112, 80, 140), (156, 120, 182), (196, 166, 214), (226, 206, 238), (250, 240, 255)]
VOID = [(8, 4, 16), (20, 10, 34), (36, 20, 58), (56, 34, 86), (82, 54, 118), (120, 90, 160)]
IRIS = [(3, 65, 80), (10, 80, 96), (0, 146, 149), (41, 223, 235), (170, 250, 245)]
IRON = [(40, 40, 44), (70, 70, 76), (100, 100, 108), (140, 140, 148), (190, 190, 196)]

NAMES = ["scarab_amulet", "sun_disk", "tide_shell", "drowned_crown", "pilgrim_lantern", "ancestor_chronicle",
         "withered_bone", "nether_heart", "shulker_pearl", "void_eye"]


def pulse(t, lo=0.0, hi=1.0):
    return lo + (hi - lo) * (0.5 - 0.5 * math.cos(2 * math.pi * t))


# ---------------------------------------------------------------- the ten artifacts
def scarab_amulet(t):
    wing = [(7.6, 6.6), (4.5, 5.2), (1.2, 5.0), (0.8, 6.6), (2.0, 8.6), (4.6, 9.8), (7.6, 10.2)]
    wings = [wing, mirror(wing)]

    def wing_h(x, y):
        best = None
        for w in wings:
            h = pillow(sd_poly(x, y, w), 1.2, 1.4)
            if h is not None:
                best = h if best is None else max(best, h)
        return best

    def feathers(x, y):
        return -1 if abs(x - 8) > 2 and (abs(x - 8) + (y - 5) * 0.6) % 2.2 < 0.55 else 0

    def body(x, y):
        h = ellipsoid(x, y, 8, 10.4, 3.1, 3.3, 3.2)
        if h is None:
            return None
        if y > 8.2 and abs(x - 8) < 0.45:
            h -= 1.0
        return h

    legs = [((5.6, 12.6), (3.6, 14.2)), ((10.4, 12.6), (12.4, 14.2))]
    return render([
        Layer(lambda x, y: ring(x, y, 8, 2.4, 1.3, 0.55, 0.8), GOLD),
        Layer(lambda x, y: max((pillow(sd_capsule(x, y, *a, *b, 0.55), 0.5, 0.6) or -1) for a, b in legs) if any(
            sd_capsule(x, y, *a, *b, 0.55) > 0 for a, b in legs) else None, GOLD),
        Layer(wing_h, GOLD, tone=feathers),
        Layer(body, LAPIS),
        Layer(lambda x, y: ellipsoid(x, y, 8, 6.5, 1.9, 1.4, 2.0), LAPIS),
    ], sweep=(t, 0.06) if t else None)


def sun_disk(t):
    grow = pulse(t, 0, 0.9) if t else 0
    rays = []
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        tip = 7.4 + grow * (k % 2)
        rays.append([(8 + math.cos(a - 0.26) * 4.4, 8 + math.sin(a - 0.26) * 4.4),
                     (8 + math.cos(a) * tip, 8 + math.sin(a) * tip),
                     (8 + math.cos(a + 0.26) * 4.4, 8 + math.sin(a + 0.26) * 4.4)])

    def rays_h(x, y):
        for r in rays:
            h = pillow(sd_poly(x, y, r), 0.7, 0.8)
            if h is not None:
                return h
        return None

    def disk(x, y):
        s = sd_circle(x, y, 8, 8, 5.2)
        if s <= 0:
            return None
        if s < 1.2:
            return 1.6 * math.sqrt(1 - (1 - s / 1.2) ** 2)
        h = 1.6 - 0.6 * min((s - 1.2) / 0.6, 1)
        if abs(math.hypot(x - 8, y - 8) - 2.9) < 0.35:
            h -= 0.5
        return h

    glow = pulse(t, 0, 2) if t else 0
    return render([
        Layer(rays_h, GOLD[:5]),
        Layer(disk, GOLD),
        Layer(lambda x, y: sphere(x, y, 8, 8, 1.9, 2.2), RUBY, tone=lambda x, y: round(glow)),
    ])


def tide_shell(t):
    hinge = (8, 13.4)
    fan = [hinge] + [(8 + (10.0 + 0.45 * math.cos(math.radians(a) * 9)) * math.sin(math.radians(a)),
                      13.4 - (10.0 + 0.45 * math.cos(math.radians(a) * 9)) * math.cos(math.radians(a))) for a in range(-62, 63, 3)]

    def shell(x, y):
        s = sd_poly(x, y, fan)
        h = pillow(s, 2.4, 2.0)
        if h is None:
            return None
        a = math.atan2(x - hinge[0], hinge[1] - y)
        d = math.hypot(x - hinge[0], y - hinge[1])
        return h

    rays = [math.radians(a) for a in (-50, -30, -10, 10, 30, 50)]

    def groove(x, y):
        d = math.hypot(x - hinge[0], y - hinge[1])
        if d < 3.0:
            return 0
        off = min(abs(seg_dist(x, y, hinge[0], hinge[1], hinge[0] + 11 * math.sin(r), hinge[1] - 11 * math.cos(r))) for r in rays)
        return -2 if off < 0.5 else (1 if off > 1.3 else 0)

    ear = [(4.2, 11.6), (7.6, 11.6), (7.6, 14.6), (4.8, 14.6)]
    sparkle = [(6, 12, (255, 255, 255))] if t and 0.4 < t < 0.6 else []
    return render([
        Layer(lambda x, y: max(pillow(sd_poly(x, y, ear), 0.8, 0.9) or -1, pillow(sd_poly(x, y, mirror(ear)), 0.8, 0.9) or -1)
              if max(sd_poly(x, y, ear), sd_poly(x, y, mirror(ear))) > 0 else None, SHELL),
        Layer(shell, SHELL, tone=groove),
        Layer(lambda x, y: sphere(x, y, 8, 12.4, 1.5, 1.6), PEARL),
    ], overlays=sparkle)


def drowned_crown(t):
    spikes = [(2.5, 4.0), (5.25, 5.4), (8.0, 2.4), (10.75, 5.4), (13.5, 4.0)]

    def spike_h(x, y):
        best = None
        for cx, tip in spikes:
            w = 1.05 if cx != 8 else 1.25
            h = pillow(sd_poly(x, y, [(cx - w, 9.2), (cx, tip), (cx + w, 9.2)]), 0.7, 1.0)
            if h is not None:
                best = h if best is None else max(best, h)
        return best

    def band(x, y):
        if not (1.4 < x < 14.6 and 8.6 < y < 13.0):
            return None
        u = (x - 8) / 7.4
        return 1.6 * math.sqrt(max(0.0, 1 - u * u)) + pillow(min(y - 8.6, 13.0 - y), 0.6, 0.7)

    def trim(x, y):
        if not (1.4 < x < 14.6) or not (abs(y - 9.2) < 0.8 or abs(y - 12.5) < 0.6):
            return None
        u = (x - 8) / 7.4
        return 2.4 * math.sqrt(max(0.0, 1 - u * u)) + 0.3

    twinkle = int(t * 5) if t else -1
    pearls = []
    for i, (cx, tip) in enumerate(spikes):
        if i in (1, 3):
            continue
        pearls.append(Layer(lambda x, y, cx=cx, tip=tip: sphere(x, y, cx, tip - 0.3, 0.85, 1.4), PEARL,
                            tone=(lambda x, y: 2) if i == twinkle else None))
    gems = [Layer(lambda x, y, cx=cx, r=r: sphere(x, y, cx, 10.8, r, 1.6), SEA)
            for cx, r in ((4.4, 0.95), (8, 1.25), (11.6, 0.95))]
    return render([Layer(spike_h, PRISMARINE), Layer(band, PRISMARINE), Layer(trim, GOLD)] + pearls + gems)


def pilgrim_lantern(t):
    flick = (0.85 + 0.15 * math.sin(t * 2 * math.pi * 3)) if t else 1.0
    sway = math.sin(t * 2 * math.pi) * 0.4 if t else 0

    def glass(x, y):
        return 1.0 if 4.8 < x < 11.2 and 5.8 < y < 11.9 else None

    def glow(x, y):
        d = math.hypot((x - 8 - sway) / 1.5, (y - 9.4) / 2.2)
        return (1.15 - 0.42 * d) * flick

    def bars(x, y):
        if not (5.6 < y < 12.1):
            return None
        for bx in (5.1, 10.9):
            if abs(x - bx) < 0.75:
                return 1.2 * math.sqrt(1 - ((x - bx) / 0.75) ** 2)
        return None

    return render([
        Layer(lambda x, y: ring(x, y, 8, 2.3, 1.4, 0.5, 0.7), IRON),
        Layer(glass, FLAME, emissive=glow, outline=True),
        Layer(bars, BRONZE),
        Layer(lambda x, y: pillow(sd_poly(x, y, [(5.2, 3.4), (10.8, 3.4), (12.2, 5.9), (3.8, 5.9)]), 0.9, 1.4), BRONZE),
        Layer(lambda x, y: pillow(sd_poly(x, y, [(3.8, 11.8), (12.2, 11.8), (11.6, 14.0), (4.4, 14.0)]), 0.9, 1.4), BRONZE),
    ])


def ancestor_chronicle(t):
    glow = pulse(t, 0, 2) if t else 0

    def cover(x, y):
        return pillow(sd_poly(x, y, [(3.2, 1.4), (12.6, 1.4), (12.6, 13.0), (3.2, 13.0)]), 1.0, 1.6)

    def spine(x, y):
        if not (1.4 < x < 4.0 and 1.2 < y < 13.4):
            return None
        u = (x - 2.7) / 1.3
        return 2.2 * math.sqrt(max(0.0, 1 - u * u)) + (-0.4 if abs(y - 4) < 0.3 or abs(y - 10.4) < 0.3 else 0)

    def pages(x, y):
        if (12.3 < x < 14.2 and 2.4 < y < 14.0) or (4.0 < x < 14.2 and 12.6 < y < 14.4):
            return 0.8
        return None

    def page_lines(x, y):
        return -1 if (x > 12.6 and int(x * 2) % 2 == 0) or (y > 12.9 and int(y * 2) % 2 == 1) else 0

    corners = [[(3.2, 1.4), (5.6, 1.4), (3.2, 3.8)], [(12.6, 1.4), (10.2, 1.4), (12.6, 3.8)],
               [(3.2, 13.0), (5.6, 13.0), (3.2, 10.6)], [(12.6, 13.0), (10.2, 13.0), (12.6, 10.6)]]

    def corner_h(x, y):
        for c in corners:
            h = pillow(sd_poly(x, y, c), 0.5, 2.0)
            if h is not None:
                return h
        return None

    return render([
        Layer(pages, PAPER, tone=page_lines),
        Layer(cover, LEATHER),
        Layer(spine, LEATHER),
        Layer(corner_h, GOLD),
        Layer(lambda x, y: ring(x, y, 7.9, 7.2, 2.4, 0.55, 2.4), GOLD, tone=lambda x, y: round(glow)),
        Layer(lambda x, y: sphere(x, y, 7.9, 7.2, 0.95, 2.6), SEA if not t else SEA, tone=lambda x, y: round(glow)),
        Layer(lambda x, y: pillow(sd_poly(x, y, [(12.0, 6.4), (14.8, 6.4), (14.8, 8.4), (12.0, 8.4)]), 0.5, 2.0), GOLD),
    ])


def withered_bone(t):
    a, b = (3.6, 12.4), (12.4, 3.6)
    knobs = [(13.3, 4.4), (11.6, 2.7), (4.4, 13.3), (2.7, 11.6)]

    def bone(x, y):
        best = None
        d = seg_dist(x, y, *a, *b)
        if d < 1.15:
            best = 1.5 * math.sqrt(1 - (d / 1.15) ** 2)
        for kx, ky in knobs:
            h = sphere(x, y, kx, ky, 1.45, 1.8)
            if h is not None:
                best = h if best is None else max(best, h)
        return best

    level = pulse(t, 0.35, 1.0) if t else 0.8
    cracks = [(6.2, 9.6), (7.0, 9.0), (9.0, 7.0), (9.6, 6.4)]
    return render([
        Layer(bone, ASH),
        Layer(lambda x, y: 1.0 if any(math.hypot(x - cx, y - cy) < 0.5 for cx, cy in cracks) else None, SOUL,
              emissive=lambda x, y: level, outline=False),
    ])


def heart_points(scale=1.0):
    pts = []
    for i in range(48):
        s = i / 48 * 2 * math.pi
        x = 16 * math.sin(s) ** 3
        y = -(13 * math.cos(s) - 5 * math.cos(2 * s) - 2 * math.cos(3 * s) - math.cos(4 * s))
        pts.append((x, y))
    xs, ys = [p[0] for p in pts], [p[1] for p in pts]
    cx, cy = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2
    k = 13.4 / (max(xs) - min(xs)) * scale
    return [(8 + (x - cx) * k, 8.3 + (y - cy) * k) for x, y in pts]


def nether_heart(t):
    beat = (1.0 + 0.07 * max(0.0, math.sin(t * 2 * math.pi * 2))) if t else 1.0
    outline = heart_points(beat)
    veins = [((8, 4.6), (8, 8.2)), ((8, 8.2), (6.2, 10.8)), ((8, 8.2), (10.4, 9.8)), ((4.8, 5.0), (6.0, 7.6)),
             ((11.2, 5.2), (10.0, 7.2))]
    heat = pulse(t, 0.5, 1.0) if t else 0.85

    def heart(x, y):
        return pillow(sd_poly(x, y, outline), 3.6, 3.4)

    def vein(x, y):
        if heart(x, y) is None:
            return None
        return 1.0 if any(seg_dist(x, y, *a, *b) < 0.42 for a, b in veins) else None

    return render([
        Layer(heart, CRIMSON),
        Layer(vein, LAVA, emissive=lambda x, y: heat, outline=False),
    ])


def shulker_pearl(t):
    swirl = t * 2 * math.pi if t else 0

    def mottle(x, y):
        return -1 if math.sin(x * 1.5 + swirl) * math.cos(y * 1.3 - swirl * 0.5) > 0.72 else 0

    def cup(x, y):
        if y < 10.2:
            return None
        h = ellipsoid(x, y, 8, 10.2, 6.4, 4.4, 2.8)
        if h is None:
            return None
        if abs(y - 10.9) < 0.35:
            h += 0.5
        return h

    def lid(x, y):
        if y > 6.2:
            return None
        h = ellipsoid(x, y, 8, 6.2, 6.4, 4.6, 2.2)
        if h is not None and abs(y - 5.4) < 0.35:
            h -= 0.5
        return h

    return render([
        Layer(lid, SHULKER),
        Layer(lambda x, y: sphere(x, y, 8, 8.2, 3.6, 3.6), LAVENDER, tone=mottle),
        Layer(cup, SHULKER),
    ])


def void_eye(t):
    look = math.sin(t * 2 * math.pi) * 1.1 if t else 0
    blink = t and 0.45 < t < 0.55

    def iris_ramp(x, y):
        dx, dy = x - (8 + look), y - 8
        if abs(dx) < 0.55 and abs(dy) < 2.0:
            return [(0, 0, 0)] * 3 + [(20, 30, 40)] * 2
        if math.hypot(dx, dy) < 2.7:
            return IRIS
        return VOID

    def eye(x, y):
        if blink and abs(y - 8) > 1.0:
            return None
        return sphere(x, y, 8, 8, 5.8, 5.8)

    specks = [] if not t else [(int(8 + 7 * math.cos(t * 2 * math.pi + k)), int(8 + 7 * math.sin(t * 2 * math.pi + k)), (190, 120, 255))
                                for k in (0, 2.1, 4.2)]
    return render([Layer(eye, iris_ramp)], overlays=specks)


DRAW = {n: globals()[n] for n in NAMES}


def draw(name, t=0.0):
    return DRAW[name](t)
