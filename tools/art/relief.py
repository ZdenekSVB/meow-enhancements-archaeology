"""Tiny relief renderer for 16x16 item art.

Shapes are height fields over continuous pixel coordinates. Each pixel is lit from the top left and the light is
quantized onto a colour ramp taken from (or matched to) vanilla textures, so the result keeps the vanilla look:
hard pixels, few tones, coloured outline that is lighter on the lit side, shadow where a layer sits on another.
"""
import math

from PIL import Image

LIGHT = (-0.55, -0.75, 1.0)
_L = math.sqrt(sum(v * v for v in LIGHT))
LIGHT = tuple(v / _L for v in LIGHT)


# ---------------------------------------------------------------- distance helpers (positive = inside)
def sd_circle(x, y, cx, cy, r):
    return r - math.hypot(x - cx, y - cy)


def sd_ellipse(x, y, cx, cy, rx, ry):
    return (1 - math.hypot((x - cx) / rx, (y - cy) / ry)) * min(rx, ry)


def seg_dist(x, y, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy or 1)))
    return math.hypot(x - ax - t * dx, y - ay - t * dy)


def sd_poly(x, y, pts):
    inside = False
    d = 1e9
    n = len(pts)
    for i in range(n):
        ax, ay = pts[i]
        bx, by = pts[(i + 1) % n]
        if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax:
            inside = not inside
        d = min(d, seg_dist(x, y, ax, ay, bx, by))
    return d if inside else -d


def sd_capsule(x, y, ax, ay, bx, by, r):
    return r - seg_dist(x, y, ax, ay, bx, by)


def mirror(pts, axis=8.0):
    return [(2 * axis - x, y) for x, y in reversed(pts)]


# ---------------------------------------------------------------- height profiles
def pillow(sd, bevel, height=2.0):
    """Flat top with a rounded bevel of the given width."""
    if sd <= 0:
        return None
    t = min(sd / bevel, 1.0)
    return height * math.sqrt(1 - (1 - t) ** 2)


def sphere(x, y, cx, cy, r, height=None):
    d2 = (x - cx) ** 2 + (y - cy) ** 2
    if d2 >= r * r:
        return None
    return (height or r) * math.sqrt(1 - d2 / (r * r))


def ellipsoid(x, y, cx, cy, rx, ry, height):
    q = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
    return None if q >= 1 else height * math.sqrt(1 - q)


def ring(x, y, cx, cy, radius, width, height=1.0):
    d = abs(math.hypot(x - cx, y - cy) - radius)
    return None if d >= width else height * math.sqrt(1 - (d / width) ** 2)


# ---------------------------------------------------------------- layers and rendering
class Layer:
    """height(x, y) -> float | None; ramp: colours dark to light (or ramp_at(x, y) -> ramp).

    emissive layers ignore light: glow(x, y) -> 0..1 picks the colour.
    tone(x, y) -> int shifts the lit index (engraved lines, spots).
    """

    def __init__(self, height, ramp, emissive=None, tone=None, outline=True, shine=1.0, ao=True):
        self.height, self.ramp, self.emissive, self.tone = height, ramp, emissive, tone
        self.outline, self.shine, self.ao = outline, shine, ao

    def ramp_at(self, x, y):
        return self.ramp(x, y) if callable(self.ramp) else self.ramp


def _normal(fn, x, y, e=0.35, k=1.0):
    def h(px, py):
        v = fn(px, py)
        return 0.0 if v is None else v
    dx = (h(x + e, y) - h(x - e, y)) / (2 * e)
    dy = (h(x, y + e) - h(x, y - e)) / (2 * e)
    n = (-dx * k, -dy * k, 1.0)
    m = math.sqrt(sum(v * v for v in n))
    return tuple(v / m for v in n)


def render(layers, size=16, overlays=(), ambient=0.08, sweep=None):
    """Returns an RGBA image. overlays: list of (x, y, rgb) drawn last. sweep: (pos, width) moving shine."""
    owner = [[None] * size for _ in range(size)]
    index = [[0] * size for _ in range(size)]
    color = [[None] * size for _ in range(size)]
    for li, layer in enumerate(layers):
        for py in range(size):
            for px in range(size):
                x, y = px + 0.5, py + 0.5
                h = layer.height(x, y)
                if h is None:
                    continue
                ramp = layer.ramp_at(x, y)
                if layer.emissive:
                    g = max(0.0, min(1.0, layer.emissive(x, y)))
                    i = round(g * (len(ramp) - 1))
                else:
                    n = _normal(layer.height, x, y)
                    diff = max(0.0, sum(a * b for a, b in zip(n, LIGHT)))
                    r = 2 * diff * n[2] - LIGHT[2]
                    spec = max(0.0, r) ** 24 * layer.shine
                    v = ambient + (1 - ambient) * diff ** 1.4 + spec * 0.9
                    i = round(min(1.0, v) * (len(ramp) - 1))
                    if layer.tone:
                        i += layer.tone(x, y)
                    if sweep and len(ramp) > 3:
                        pos, width = sweep
                        if abs((px + py) / (2 * size) - pos) < width:
                            i += 2
                owner[py][px] = li
                index[py][px] = max(0, min(len(ramp) - 1, i))
                color[py][px] = ramp
    # contact shadow: a pixel whose upper or left neighbour belongs to a higher layer gets one step darker
    for py in range(size):
        for px in range(size):
            li = owner[py][px]
            if li is None or layers[li].emissive or not layers[li].ao:
                continue
            for nx, ny in ((px - 1, py), (px, py - 1)):
                if 0 <= nx < size and 0 <= ny < size and owner[ny][nx] is not None and owner[ny][nx] > li:
                    index[py][px] = max(0, index[py][px] - 1)
                    break
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for py in range(size):
        for px in range(size):
            if owner[py][px] is not None:
                im.putpixel((px, py), tuple(color[py][px][index[py][px]]) + (255,))
    # coloured outline, one step lighter on the lit (top/left) side
    out = im.copy()
    for py in range(size):
        for px in range(size):
            if owner[py][px] is not None:
                continue
            best = None
            for nx, ny, lit in ((px + 1, py, True), (px, py + 1, True), (px - 1, py, False), (px, py - 1, False)):
                if 0 <= nx < size and 0 <= ny < size and owner[ny][nx] is not None and layers[owner[ny][nx]].outline:
                    ramp = color[ny][nx]
                    c = ramp[1 if lit and len(ramp) > 4 else 0]
                    if best is None or not lit:
                        best = c
            if best is not None:
                out.putpixel((px, py), tuple(best) + (255,))
    for x, y, rgb in overlays:
        if 0 <= x < size and 0 <= y < size:
            out.putpixel((x, y), tuple(rgb) + (255,))
    return out
