#!/usr/bin/env python3
"""Build the str4tus pixel-art brand assets.

Hand-authored pixel grids (no resampling of external art), rendered with
nearest-neighbour integer scaling only:

  * mascot: 30x19 interior cloud (outline auto-generated, 32x21 canvas)
  * wordmark: 5x7 chunky lowercase pixel letters with a 1px slate shadow
  * palette: white, pale ice blue, slate blue, pink, dark navy #14141c

Run:  PYTHONPATH=/tmp/pylib python3 tools/branding/build_brand_assets.py
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, "app/src/main/res")
BRAND = os.path.join(ROOT, "docs/brand")

# ---------- palette ----------
BG = "#14141c"
NAVY = "#14141c"
WHITE = "#ffffff"
ICE_LIGHT = "#d9ecfb"
ICE = "#a9d2f0"
SLATE = "#5c7194"
PINK = "#ff9db8"
PINK_DEEP = "#ff7fa6"
DROP = "#8ec6f2"

GRID_PALETTE = {
    ".": None,
    "K": NAVY,
    "W": WHITE,
    "L": ICE_LIGHT,
    "I": ICE,
    "E": NAVY,
    "H": WHITE,
    "B": PINK,
    "P": PINK_DEEP,
    "R": DROP,
    "S": WHITE,
    "T": SLATE,
}

# ---------- mascot interior (30 wide) ----------
INTERIOR = [
    "............WWWWWW............",
    "..........WWWWWWWWWW..........",
    "........WWWWWWWWWWWWWW........",
    "......WWWWWWWWWWWWWWWWWW......",
    "....WWWWWWWWWWWWWWWWWWWWWW....",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "..WWWWWWWWWWWWWWWWWWWWWWWWWW..",
    "...WWWWWWWWWWWWWWWWWWWWWWWW...",
    "....WWWWWWWWWWWWWWWWWWWWWW....",
    "......WWWWWWWWWWWWWWWWWW......",
    ".........WW........WW.........",
    ".........WW........WW.........",
]


def shade(x, y):
    """Pale ice-blue shading on the lower and right parts of the cloud."""
    # bottom rows
    if y >= 16:
        return "I"
    if y == 15:
        return "I" if x >= 12 else "L"
    if y == 14:
        return "L" if x >= 10 else "W"
    # legs: left white, right icy, both feet icy
    if y in (17, 18):
        if x in (19, 20):
            return "I"
        return "W"
    # right side: a thin pale rim, not a broad stripe
    if 4 <= y <= 13:
        if x >= 26:
            return "I"
        if x == 25:
            return "L"
    if y == 3 and x >= 22:
        return "L"
    if y == 2 and x >= 19:
        return "L"
    return "W"


def build_body():
    """Interior shaded grid, then a stepped 1px outline, with a 1px margin."""
    gw, gh = 30, len(INTERIOR)
    cells = {}
    for y, row in enumerate(INTERIOR):
        assert len(row) == gw, (y, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                cells[(x, y)] = shade(x, y)
    # 1px outline: any empty cell with an 8-neighbour inside the shape
    outline = set()
    for (x, y) in cells:
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                p = (x + dx, y + dy)
                if p not in cells:
                    outline.add(p)
    grid = [["." for _ in range(gw + 2)] for _ in range(gh + 2)]
    for (x, y) in outline:
        grid[y + 1][x + 1] = "K"
    for (x, y), c in cells.items():
        grid[y + 1][x + 1] = c
    return ["".join(r) for r in grid]


# The static face sits on the 32x21 body grid (one cell of margin).
EYE_L = (11, 7)
EYE_R = (20, 7)


def grid_dim(rows):
    return len(rows[0]), len(rows)


def setc(grid, x, y, ch):
    if 0 <= y < len(grid) and 0 <= x < len(grid[0]):
        grid[y][x] = ch


def fill(grid, x0, y0, x1, y1, ch):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            setc(grid, x, y, ch)


def draw_face(grid, mood="idle", look_dx=0):
    """Draw the face on the body grid. Moods: idle, happy, sleep, surprised, love, wink, angry, dizzy, drowsy."""
    # brows (dark navy, small curved caps)
    if mood not in ("sleep", "dizzy", "happy"):
        if mood == "angry":
            for (x, y) in [(9, 5), (10, 6), (11, 6), (20, 6), (21, 6), (22, 5)]:
                setc(grid, x, y, "E")
        else:
            for (x, y) in [(9, 6), (10, 5), (11, 5), (20, 5), (21, 5), (22, 6)]:
                setc(grid, x, y, "E")
    # cheeks
    for base in (7, 22):
        fill(grid, base, 12, base + 2, 12, "B")
        fill(grid, base + 1, 11, base + 2, 11, "B")

    def eye_open(ex, ey, wide=0):
        if wide:
            fill(grid, ex - 1, ey - 1, ex + 2, ey + 4, "E")
            fill(grid, ex - 1, ey - 1, ex, ey, "W")
            setc(grid, ex, ey, "H")
            return
        fill(grid, ex + 1, ey, ex + 2, ey, "E")
        fill(grid, ex, ey + 1, ex + 2, ey + 3, "E")
        fill(grid, ex + 1, ey + 4, ex + 2, ey + 4, "E")
        setc(grid, ex, ey + 1, "H")
        setc(grid, ex, ey + 2, "H")

    def eye_arch(ex, ey):
        for (x, y) in [(ex - 1, ey + 2), (ex, ey + 1), (ex + 1, ey + 1), (ex + 2, ey + 1), (ex + 3, ey + 2)]:
            setc(grid, x, y, "E")

    def eye_shut(ex, ey):
        fill(grid, ex - 1, ey + 3, ex + 2, ey + 3, "E")

    if mood == "happy" or mood == "love":
        eye_arch(*EYE_L)
        eye_arch(*EYE_R)
    elif mood == "wink":
        eye_arch(*EYE_L)
        eye_open(EYE_R[0], EYE_R[1])
    elif mood == "sleep":
        eye_shut(*EYE_L)
        eye_shut(*EYE_R)
    elif mood == "surprised":
        eye_open(EYE_L[0], EYE_L[1], wide=1)
        eye_open(EYE_R[0], EYE_R[1], wide=1)
    elif mood == "dizzy":
        for (ex, ey) in (EYE_L, EYE_R):
            for (dx, dy) in [(0, 1), (1, 0), (1, 2), (2, 1), (0, 3), (2, 3), (1, 4)]:
                setc(grid, ex + dx, ey + dy, "E")
    elif mood == "drowsy":
        for (ex, ey) in (EYE_L, EYE_R):
            fill(grid, ex + 1, ey, ex + 2, ey, "E")
            fill(grid, ex, ey + 1, ex + 2, ey + 2, "E")
            fill(grid, ex, ey + 3, ex + 2, ey + 4, "E")
            setc(grid, ex, ey + 1, "H")
    else:  # idle
        eye_open(EYE_L[0] + look_dx, EYE_L[1])
        eye_open(EYE_R[0] + look_dx, EYE_R[1])

    # mouth: open happy smile with a pink tongue
    mx = 15
    if mood == "sleep":
        fill(grid, mx + 1, 12, mx + 2, 12, "E")
    elif mood == "angry":
        fill(grid, mx, 13, mx + 3, 13, "E")
        fill(grid, mx + 1, 12, mx + 2, 12, "E")
    elif mood == "dizzy":
        for x in (15, 17, 18):
            setc(grid, x, 12, "E")
        setc(grid, 16, 13, "E")
    elif mood == "surprised":
        fill(grid, mx + 1, 12, mx + 2, 13, "E")
    else:
        fill(grid, mx, 11, mx + 3, 11, "E")
        setc(grid, mx, 12, "E")
        setc(grid, mx + 1, 12, "P")
        setc(grid, mx + 2, 12, "P")
        setc(grid, mx + 3, 12, "E")
        fill(grid, mx + 1, 13, mx + 2, 13, "E")


def static_body_grid(mood="idle"):
    g = [list(r) for r in BODY]
    draw_face(g, mood)
    return ["".join(r) for r in g]


BODY = build_body()
BODY_W, BODY_H = grid_dim(BODY)  # 32 x 21

# sparkles and raindrops drawn under the legs (rows 21..24 of a 32x25 canvas)
RAIN_ROWS = 4


def with_rain(grid, drops=True, sparkles=True):
    out = [list(r) for r in grid] + [["." for _ in range(BODY_W)] for _ in range(RAIN_ROWS)]
    if sparkles:
        for (cx, cy) in [(6, 22), (25, 21)]:
            for (dx, dy) in [(0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)]:
                setc(out, cx + dx, cy + dy, "L")
    if drops:
        for i, x in enumerate((9, 16, 23)):
            y = 21 + (i * 2) % 3
            setc(out, x, y, "R")
            if y + 1 < len(out):
                setc(out, x, y + 1, "R")
    return ["".join(r) for r in out]


# ---------- wordmark: chunky lowercase pixel "str4tus" ----------
GLYPHS = {
    "s": [".####", "#....", "#....", ".###.", "....#", "....#", "####."],
    "t": [".#...", ".#...", "###..", ".#...", ".#...", ".#...", "..##."],
    "r": ["#....", "#....", "##...", "#.#..", "#....", "#....", "#...."],
    "4": ["...#.", "..#..", ".#...", "#.#..", "#####", "...#.", "...#."],
    "u": ["#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."],
}


def build_wordmark():
    letters = "str4tus"
    glyph_w, gap, h = 5, 1, 7
    w = len(letters) * glyph_w + (len(letters) - 1) * gap
    fg = [["." for _ in range(w)] for _ in range(h)]
    gx = 0
    for ch in letters:
        g = GLYPHS[ch]
        for y in range(h):
            for x in range(glyph_w):
                if g[y][x] == "#":
                    fg[y][gx + x] = "W"
        gx += glyph_w + gap
    # 1px slate-blue drop shadow down-right
    out = [["." for _ in range(w + 1)] for _ in range(h + 1)]
    for y in range(h + 1):
        for x in range(w + 1):
            if y < h and x < w and fg[y][x] == "W":
                out[y][x] = "W"
            elif (y > 0 and x > 0 and fg[y - 1][x - 1] == "W") or (y > 0 and x < w and fg[y - 1][x] == "W"):
                out[y][x] = "T"
    return ["".join(r) for r in out], w + 1, h + 1


WORDMARK, WM_W, WM_H = build_wordmark()


# ---------- renderers ----------
def grid_image(rows, palette=GRID_PALETTE, cell=1):
    h, w = len(rows), len(rows[0])
    im = Image.new("RGBA", (w * cell, h * cell), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            col = palette.get(ch)
            if col:
                d.rectangle([x * cell, y * cell, (x + 1) * cell - 1, (y + 1) * cell - 1], fill=col)
    return im


def mono_rows(rows, holes=True):
    """White silhouette; eyes, mouth, blush become transparent holes for themed/notification icons."""
    out = []
    for y, row in enumerate(rows):
        line = []
        for x, ch in enumerate(row):
            line.append("W" if ch in ("K", "W", "L", "I", "K") or ch == "K" else ".")
        out.append(line)
    return out


def white_silhouette(rows):
    """All opaque cells white, face cells (E/H/B/P) transparent holes."""
    out = []
    for row in rows:
        out.append("".join("W" if ch in ("K", "W", "L", "I") else "." for ch in row))
    return out


def rgba(hexcol, alpha=255):
    hexcol = hexcol.lstrip("#")
    return (int(hexcol[0:2], 16), int(hexcol[2:4], 16), int(hexcol[4:6], 16), alpha)


def canvas(w, h, bg=BG):
    return Image.new("RGBA", (w, h), rgba(bg) if bg else (0, 0, 0, 0))


def paste_grid(im, rows, cell, cx, cy, palette=GRID_PALETTE):
    g = grid_image(rows, palette, cell)
    im.alpha_composite(g, (cx - g.width // 2, cy - g.height // 2))
    return im


def logo_image(size, word_scale, mascot_scale, rain=True, bg=BG, sparkles=True):
    """Full logo: wordmark on top, mascot with rain/sparkles below, centered."""
    im = canvas(size, size, bg)
    body = with_rain(static_body_grid("idle"), drops=rain, sparkles=sparkles)
    mascot = grid_image(body, GRID_PALETTE, mascot_scale)
    word = grid_image(WORDMARK, GRID_PALETTE, word_scale)
    gap = max(8, size // 40)
    total_h = word.height + gap + mascot.height
    top = (size - total_h) // 2
    im.alpha_composite(word, ((size - word.width) // 2, top))
    im.alpha_composite(mascot, ((size - mascot.width) // 2, top + word.height + gap))
    return im


def rounded_mask(size, radius):
    """Hard pixel rounded square (no anti-aliasing)."""
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=255)
    return mask


def pixel_circle_mask(size):
    """Hard pixel circular mask."""
    mask = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(mask)
    # snap radius to whole pixels, draw from pixel centres: no AA
    c = (size - 1) / 2.0
    r = size / 2.0 - 0.5
    px = mask.load()
    for y in range(size):
        for x in range(size):
            if (x - c) ** 2 + (y - c) ** 2 <= r * r + 0.5:
                px[x, y] = 255
    return mask


def make_launcher(size, round_icon=False):
    """Legacy/round launcher icon: dark rounded tile with the mascot, hard pixels."""
    body = static_body_grid("idle")
    cell = max(1, int(size * 0.80) // BODY_W)
    im = canvas(size, size, BG)
    # mascot centred on the icon's face (slightly above centre: room for legs)
    g = grid_image(body, GRID_PALETTE, cell)
    im.alpha_composite(g, ((size - g.width) // 2, (size - g.height) // 2))
    mask = pixel_circle_mask(size) if round_icon else rounded_mask(size, max(2, size // 6))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def make_foreground(size, mono=False):
    body = static_body_grid("idle")
    rows = white_silhouette(body) if mono else body
    cell = max(1, size // 54)
    im = canvas(size, size, bg=None)
    g = grid_image(rows, {"W": WHITE, ".": None} if mono else GRID_PALETTE, cell)
    im.alpha_composite(g, ((size - g.width) // 2, (size - g.height) // 2 + cell))
    return im


def write_xml_vector(path, rows, view_w, view_h, width_dp, height_dp, translate, scale, mono=False):
    """Emit a VectorDrawable from a pixel grid: one path per color, 1-unit rects, no AA source."""
    colors = {"W": WHITE, "L": ICE_LIGHT, "I": ICE, "K": NAVY, "E": NAVY, "H": WHITE, "B": PINK, "P": PINK_DEEP}
    groups = {}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if mono:
                if ch not in ("K", "W", "L", "I"):
                    continue
                col = WHITE
            else:
                col = colors.get(ch)
                if not col:
                    continue
            groups.setdefault(col, []).append((x, y))
    # for mono: eyes/mouth are holes -> cut with evenOdd against silhouette
    holes = []
    if mono:
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in ("E", "H", "B", "P"):
                    holes.append((x, y))
    paths = []
    for col, cells in groups.items():
        d = "".join(f"M{x},{y}h1v1h-1z" for (x, y) in cells)
        paths.append(f'    <path android:fillColor="{col}" android:pathData="{d}" />')
    # Mono: one white path of only the silhouette cells. Face cells are simply omitted,
    # so the eyes and mouth stay transparent holes (white-only with transparency).
    if mono:
        seen = set()
        parts = []
        for col, cells in groups.items():
            for (x, y) in cells:
                if (x, y) not in seen:
                    seen.add((x, y))
                    parts.append(f"M{x},{y}h1v1h-1z")
        paths = [f'    <path android:fillColor="#FFFFFF" android:pathData="{"".join(parts)}" />']
    body = "\n".join(paths)
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- str4tus pixel mascot, generated by tools/branding/build_brand_assets.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{width_dp}dp" android:height="{height_dp}dp"
    android:viewportWidth="{view_w}" android:viewportHeight="{view_h}">
    <group android:translateX="{translate[0]}" android:translateY="{translate[1]}" android:scaleX="{scale}" android:scaleY="{scale}">
{body}
    </group>
</vector>
'''
    with open(path, "w", encoding="utf-8") as f:
        f.write(xml)


def widget_card(w, h, radius=48):
    body = with_rain(static_body_grid("idle"))
    im = canvas(w, h, BG)
    cell = max(1, min((w - radius) // BODY_W, (h - radius) // len(body)))
    g = grid_image(body, GRID_PALETTE, cell)
    im.alpha_composite(g, ((w - g.width) // 2, (h - g.height) // 2))
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    out.paste(im, (0, 0), rounded_mask(min(w, h), radius) if w == h else rounded_mask(h, radius).resize((w, h), Image.Resampling.NEAREST))
    return out


def banner(w, h):
    im = canvas(w, h, BG)
    # subtle pixel stars / sparkles
    d = ImageDraw.Draw(im)
    import random
    rnd = random.Random(4)
    for _ in range(28):
        x, y = rnd.randrange(8, w - 8), rnd.randrange(8, h - 8)
        s = 3
        if not (w * 0.18 < x < w * 0.82 and h * 0.18 < y < h * 0.82):
            d.rectangle([x, y, x + s - 1, y + s - 1], fill=rgba(SLATE))
    body = with_rain(static_body_grid("idle"))
    mascot_scale = max(2, min(int(h * 0.62) // len(body), int(w * 0.36) // BODY_W))
    word_scale = max(2, min(int(h * 0.18) // WM_H, int(w * 0.44) // WM_W))
    word = grid_image(WORDMARK, GRID_PALETTE, word_scale)
    mascot = grid_image(body, GRID_PALETTE, mascot_scale)
    gap = max(16, h // 20)
    # side by side: wordmark left, mascot right
    total_w = word.width + gap + mascot.width
    x0 = (w - total_w) // 2
    logo_top = (h - max(word.height, mascot.height)) // 2
    im.alpha_composite(word, (x0, logo_top + (max(word.height, mascot.height) - word.height) // 2))
    im.alpha_composite(mascot, (x0 + word.width + gap, logo_top + (max(word.height, mascot.height) - mascot.height) // 2))
    return im


def save_webp(im, path, quality=92):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, "WEBP", quality=quality, method=6)


def main():
    os.makedirs(BRAND, exist_ok=True)
    body = static_body_grid("idle")
    full = with_rain(body)

    # preview contact sheet (for visual review)
    prev = canvas(1200, 620, BG)
    paste_grid(prev, full, 10, 260, 380)
    paste_grid(prev, body, 14, 840, 400)
    word = grid_image(WORDMARK, GRID_PALETTE, 8)
    prev.alpha_composite(word, ((prev.width - word.width) // 2, 24))
    prev.save(os.path.join(BRAND, "preview.png"))

    # master art
    logo_image(1024, word_scale=12, mascot_scale=20).save(os.path.join(BRAND, "str4tus-logo.png"))
    m = grid_image(full, GRID_PALETTE, 16)
    m.save(os.path.join(BRAND, "str4tus-mascot.png"))
    grid_image(WORDMARK, GRID_PALETTE, 12).save(os.path.join(BRAND, "str4tus-wordmark.png"))

    # play store and promo
    logo_image(512, word_scale=6, mascot_scale=10).save(os.path.join(ROOT, "app/src/main/ic_launcher-playstore.png"))
    promo = logo_image(1080, word_scale=12, mascot_scale=20)
    promo.save(os.path.join(BRAND, "str4tus-promo-1080.png"))

    # 48px white-only notification icon reference (transparent background)
    mono = white_silhouette(body)
    stat = canvas(48, 48, bg=None)
    paste_grid(stat, mono, 1, 24, 24, {"W": WHITE, ".": None})
    stat.save(os.path.join(BRAND, "ic_stat_48.png"))

    # docs banners
    save_webp(banner(1600, 640), os.path.join(ROOT, "docs/readme/banner.webp"))
    banner(1280, 720).save(os.path.join(ROOT, "docs/banner.png"))

    # widget previews
    for name, (w, h) in {"widget_sample_small": (340, 340), "widget_sample_wide": (700, 340), "widget_sample_large": (700, 740)}.items():
        wc = widget_card(w, h)
        wc.save(os.path.join(RES, "drawable-nodpi", name + ".webp"), "WEBP", quality=92, method=6)

    # launcher PNGs
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    fg_sizes = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for d, s in densities.items():
        folder = os.path.join(RES, f"mipmap-{d}")
        os.makedirs(folder, exist_ok=True)
        make_launcher(s).save(os.path.join(folder, "ic_launcher.png"))
        make_launcher(s, round_icon=True).save(os.path.join(folder, "ic_launcher_round.png"))
        fs = fg_sizes[d]
        make_foreground(fs).save(os.path.join(folder, "ic_launcher_foreground.png"))
        make_foreground(fs, mono=True).save(os.path.join(folder, "ic_launcher_monochrome.png"))
        canvas(fs, fs, BG).save(os.path.join(folder, "ic_launcher_background.png"))

    # adaptive XMLs
    for name in ("ic_launcher", "ic_launcher_round"):
        p = os.path.join(RES, "mipmap-anydpi-v26", name + ".xml")
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, "w", encoding="utf-8") as f:
            f.write(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- str4tus adaptive icon: dark navy tile, pixel cloud mascot inside the safe zone -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
''')

    # vector drawables for the selectable app icons and notification icon
    # mascot body 32x21, scaled x2 into a 64x42 box, centred in 108x108
    tx, ty = (108 - BODY_W * 2) // 2, (108 - BODY_H * 2) // 2
    os.makedirs(os.path.join(RES, "drawable"), exist_ok=True)
    for name in ("ic_fg_look_cloud", "ic_fg_cloud_light", "ic_fg_look_cloud_winter", "ic_fg_cloud_light_winter"):
        write_xml_vector(os.path.join(RES, "drawable", name + ".xml"), body, 108, 108, 108, 108, (tx, ty), 2)
    write_xml_vector(os.path.join(RES, "drawable", "ic_mono_look_cloud.xml"), body, 108, 108, 108, 108, (tx, ty), 2, mono=True)
    # notification icon: 48dp white-only with transparent face cut-outs, viewport 48x48
    write_xml_vector(os.path.join(RES, "drawable", "ic_stat.xml"), body, 48, 48, 48, 48, ((48 - BODY_W) // 2, (48 - BODY_H) // 2), 1, mono=True)

    # Kotlin grid data (single source of truth for the in-app renderer)
    kt = os.path.join(ROOT, "app/src/main/java/app/str4tus/ui/components/Str4tusArtGrid.kt")
    with open(kt, "w", encoding="utf-8") as f:
        f.write("package app.str4tus.ui.components\n\n")
        f.write("// Generated by tools/branding/build_brand_assets.py. Do not edit by hand.\n\n")
        f.write("/** The str4tus pixel cloud body: 32x21 grid, 1px margin, outline included. K outline, W white, L pale ice, I ice, . transparent. */\n")
        f.write("internal val STR4TUS_BODY: List<String> = listOf(\n")
        for row in body:
            f.write(f'    "{row}",\n')
        f.write(")\n\n")
        f.write(f"internal const val STR4TUS_BODY_W = {BODY_W}\n")
        f.write(f"internal const val STR4TUS_BODY_H = {BODY_H}\n")
        f.write(f"internal const val STR4TUS_CANVAS_H = {len(full)}\n\n")
        f.write("/** The chunky pixel wordmark \"str4tus\" with its 1px slate drop shadow (W white, T slate). */\n")
        f.write("internal val STR4TUS_WORDMARK: List<String> = listOf(\n")
        for row in WORDMARK:
            f.write(f'    "{row}",\n')
        f.write(")\n")
    print("built", BODY_W, BODY_H, "wordmark", WM_W, WM_H)


if __name__ == "__main__":
    main()
