#!/usr/bin/env python3
"""Build the str4tus pixel-art brand assets.

Hand-authored pixel grids (no resampling of external art), rendered with
nearest-neighbour integer scaling only:

  * mascot: bumpy 3-lobe cloud, 32x17 interior + arms/legs, 38x22 with outline
  * face: 3x4 dark oval eyes with one white highlight pixel, thin curved brows,
    wide open smile with white upper lip line and pink tongue, soft pink cheeks
  * wordmark: heavy 6x8 block pixel letters (2px+ strokes) with a 1px slate shadow
  * palette: white, pale ice blue, slate blue, pink, dark navy #14141c

Run:  PYTHONPATH=/tmp/pylib python3 tools/branding/build_brand_assets.py
"""
import os
import random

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

# ---------- mascot interior (32 wide, rows 0..16) ----------
# Three big top bumps (left, centre, right), rounded side bumps, rounded bottom.
INTERIOR = [
    ".............WWWWWW.............",
    "...........WWWWWWWWWW...........",
    "..WWWWWW..WWWWWWWWWWWW..WWWWWW..",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",
    "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",
    "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",
    "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    ".WWWWWWWWWWWWWWWWWWWWWWWWWWWWWW.",
    "...WWWWWWWWWWWWWWWWWWWWWWWWWW...",
    "......WWWWWWWWWWWWWWWWWWWW......",
]


def extra_cells():
    """Tiny arms out at the sides (mid height) and two short legs with a step."""
    cells = set()
    for y in (9, 10):
        for x in (-2, -1, 32, 33):
            cells.add((x, y))
    # legs: 2 wide, with a 1px step foot
    for y in (17, 18):
        for x in (10, 11, 20, 21):
            cells.add((x, y))
    for x in (9, 10, 11, 20, 21, 22):
        cells.add((x, 19))
    return cells


def build_body():
    """Interior cells + 8-neighbour 1px outline, with a 1px transparent margin."""
    gw, gh = 32, len(INTERIOR)
    cells = set()
    for y, row in enumerate(INTERIOR):
        assert len(row) == gw, (y, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                cells.add((x, y))
    arms_legs = extra_cells()
    cells |= arms_legs

    def rim(x, y):
        return any((x + dx, y + dy) not in cells for dx in (-1, 0, 1) for dy in (-1, 0, 1) if dx or dy)

    def shade(x, y):
        if (x, y) in arms_legs:
            if y >= 17:
                return "W" if y < 19 else "L"
            return "W"
        if y <= 16:
            if rim(x, y):
                return "I"  # 1px ice-blue rim
            if y >= 13:
                return "L"  # pale blue shading on the bottom half
            if y >= 11 and x >= 24:
                return "L"
        return "W"

    outline = set()
    for (x, y) in cells:
        for dy in (-1, 0, 1):
            for dx in (-1, 0, 1):
                p = (x + dx, y + dy)
                if p not in cells:
                    outline.add(p)
    all_cells = cells | outline
    min_x = min(x for x, _ in all_cells)
    max_x = max(x for x, _ in all_cells)
    min_y = min(y for _, y in all_cells)
    max_y = max(y for _, y in all_cells)
    grid = [["." for _ in range(max_x - min_x + 1)] for _ in range(max_y - min_y + 1)]
    for (x, y) in outline:
        grid[y - min_y][x - min_x] = "K"
    for (x, y) in cells:
        grid[y - min_y][x - min_x] = shade(x, y)
    # interior -> composite offsets (used by the app renderer and face drawing)
    return ["".join(r) for r in grid], -min_x, -min_y


BODY, OX, OY = build_body()
BODY_W, BODY_H = len(BODY[0]), len(BODY)  # 38 x 22
RAIN_ROWS = 4
CANVAS_H = BODY_H + RAIN_ROWS  # 26


def setc(grid, x, y, ch):
    if 0 <= y < len(grid) and 0 <= x < len(grid[0]):
        grid[y][x] = ch


def fill(grid, x0, y0, x1, y1, ch):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            setc(grid, x, y, ch)


# face coordinates are in interior coordinates (before OX/OY)
EYE_L = (10, 7)
EYE_R = (19, 7)


def draw_face(grid, mood="idle", look_dx=0):
    """Face on the body grid. Moods: idle, happy, sleep, surprised, love, wink, angry, dizzy, drowsy."""
    def seti(ix, iy, ch): setc(grid, ix + OX, iy + OY, ch)
    def filli(x0, y0, x1, y1, ch): fill(grid, x0 + OX, y0 + OY, x1 + OX, y1 + OY, ch)

    # soft pink oval blush cheeks (4x2, corners cut)
    for x0 in (6, 22):
        filli(x0 + 1, 12, x0 + 2, 12, "B")
        filli(x0, 13, x0 + 3, 13, "B")

    # thin curved eyebrows above the eyes
    if mood not in ("sleep", "dizzy", "happy"):
        if mood == "angry":
            pts = [(8, 6), (9, 5), (10, 5), (11, 5), (20, 5), (21, 5), (22, 5), (23, 6)]
        else:
            pts = [(8, 5), (9, 4), (10, 4), (11, 4), (20, 4), (21, 4), (22, 4), (23, 5)]
        for (x, y) in pts:
            seti(x, y, "E")

    def eye_open(ex, ey, wide=False):
        if wide:
            # 4x5 wide-eyed oval
            filli(ex, ey, ex + 3, ey + 4, "E")
            filli(ex, ey, ex, ey, "E")
            seti(ex + 1, ey + 1, "H")
            return
        # small 3x4 dark oval with one white highlight pixel
        filli(ex + 1, ey, ex + 2, ey, "E")
        filli(ex, ey + 1, ex + 2, ey + 2, "E")
        filli(ex + 1, ey + 3, ex + 2, ey + 3, "E")
        seti(ex + 1, ey + 1, "H")

    def eye_arch(ex, ey):
        for (x, y) in [(ex, ey + 2), (ex + 1, ey + 1), (ex + 2, ey + 1), (ex + 3, ey + 2)]:
            seti(x, y, "E")

    def eye_shut(ex, ey):
        filli(ex, ey + 2, ex + 3, ey + 2, "E")

    def eye_dizzy(ex, ey):
        for (dx, dy) in [(0, 0), (2, 0), (1, 1), (0, 2), (2, 2), (0, 3), (2, 3)]:
            seti(ex + dx, ey + dy, "E")

    if mood in ("happy", "love"):
        eye_arch(*EYE_L)
        eye_arch(*EYE_R)
    elif mood == "wink":
        eye_arch(*EYE_L)
        eye_open(EYE_R[0] + look_dx, EYE_R[1])
    elif mood == "sleep":
        eye_shut(*EYE_L)
        eye_shut(*EYE_R)
    elif mood == "surprised":
        eye_open(EYE_L[0] + look_dx, EYE_L[1], wide=True)
        eye_open(EYE_R[0] + look_dx, EYE_R[1], wide=True)
    elif mood == "dizzy":
        eye_dizzy(*EYE_L)
        eye_dizzy(*EYE_R)
    elif mood == "drowsy":
        for (ex, ey) in (EYE_L, EYE_R):
            filli(ex, ey + 2, ex + 2, ey + 3, "E")
            seti(ex + 1, ey + 2, "H")
    else:  # idle / angry
        eye_open(EYE_L[0] + look_dx, EYE_L[1])
        eye_open(EYE_R[0] + look_dx, EYE_R[1])

    # wide open happy smile: dark mouth, white upper lip line, pink tongue
    def smile():
        filli(13, 11, 18, 11, "E")
        seti(12, 12, "E")
        filli(13, 12, 18, 12, "W")
        seti(19, 12, "E")
        seti(12, 13, "E")
        seti(13, 13, "E")
        filli(14, 13, 17, 13, "P")
        seti(18, 13, "E")
        seti(19, 13, "E")
        filli(13, 14, 18, 14, "E")

    if mood == "sleep":
        filli(15, 13, 16, 13, "E")
    elif mood == "angry":
        filli(13, 14, 18, 14, "E")
        filli(14, 13, 17, 13, "E")
    elif mood == "dizzy":
        for x in (13, 15, 16, 18):
            seti(x, 13, "E")
        seti(14, 14, "E")
        seti(17, 14, "E")
    elif mood == "surprised":
        filli(14, 12, 17, 12, "E")
        seti(13, 13, "E"); seti(18, 13, "E")
        filli(14, 14, 17, 14, "E")
    else:
        smile()


def static_body_grid(mood="idle", look_dx=0):
    g = [list(r) for r in BODY]
    draw_face(g, mood, look_dx)
    return ["".join(r) for r in g]


# falling drops + two sparkles under the legs
def with_rain(grid, drops=True, sparkles=True):
    out = [list(r) for r in grid] + [["." for _ in range(BODY_W)] for _ in range(RAIN_ROWS)]
    if sparkles:
        # two 5-pixel sparkle plus signs
        for (cx, cy) in [(6, 23), (31, 22)]:
            for (dx, dy) in [(0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)]:
                setc(out, cx + dx, cy + dy, "L")
    if drops:
        for i, x in enumerate((10, 17, 24, 29)):
            y = BODY_H + (i % 3)
            setc(out, x, y, "R")
            if y + 1 < len(out):
                setc(out, x, y + 1, "R")
    return ["".join(r) for r in out]


# ---------- wordmark: heavy block pixel "str4tus" (6x8 letters, 1px gap) ----------
GLYPHS = {
    "s": [
        ".####.",
        "######",
        "##....",
        "##....",
        ".####.",
        "....##",
        "######",
        ".####.",
    ],
    "t": [
        "..##..",
        "..##..",
        "######",
        "######",
        "..##..",
        "..##..",
        "..##..",
        "..####",
    ],
    "r": [
        "......",
        "##.###",
        "######",
        "###...",
        "##....",
        "##....",
        "##....",
        "##....",
    ],
    "4": [
        "...##.",
        "..###.",
        ".####.",
        "##.##.",
        "######",
        "######",
        "...##.",
        "...##.",
    ],
    "u": [
        "......",
        "##..##",
        "##..##",
        "##..##",
        "##..##",
        "##..##",
        "######",
        ".####.",
    ],
}


def build_wordmark():
    letters = "str4tus"
    glyph_w, gap, h = 6, 1, 8
    w = len(letters) * glyph_w + (len(letters) - 1) * gap
    fg = [["." for _ in range(w)] for _ in range(h)]
    gx = 0
    for ch in letters:
        g = GLYPHS[ch]
        assert len(g) == h and all(len(r) == glyph_w for r in g), ch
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
            elif y > 0 and x > 0 and fg[y - 1][x - 1] == "W":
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


def white_silhouette(rows):
    """All opaque cells white, face cells (E/H/B/P) transparent holes."""
    return ["".join("W" if ch in ("K", "W", "L", "I") else "." for ch in row) for row in rows]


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
    gap = max(8, size // 28)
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
    px = mask.load()
    c = (size - 1) / 2.0
    r = size / 2.0 - 0.5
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
    g = grid_image(body, GRID_PALETTE, cell)
    im.alpha_composite(g, ((size - g.width) // 2, (size - g.height) // 2))
    mask = pixel_circle_mask(size) if round_icon else rounded_mask(size, max(2, size // 6))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, (0, 0), mask)
    return out


def fg_cell(size):
    """Whole-pixel cell so the mascot stays inside the 66dp adaptive safe zone."""
    return max(1, int(size * 64 / 108) // BODY_W)


def make_foreground(size, mono=False):
    body = static_body_grid("idle")
    rows = white_silhouette(body) if mono else body
    cell = fg_cell(size)
    im = canvas(size, size, bg=None)
    g = grid_image(rows, {"W": WHITE, ".": None} if mono else GRID_PALETTE, cell)
    im.alpha_composite(g, ((size - g.width) // 2, (size - g.height) // 2))
    return im


def check_safe_zone(im, size, label):
    """The mascot must stay within the 66dp safe zone (33dp radius) of a 108dp icon."""
    px = im.load()
    cx = cy = (size - 1) / 2.0
    scale = size / 108.0
    max_r = 0.0
    for y in range(size):
        for x in range(size):
            if px[x, y][3] > 0:
                max_r = max(max_r, ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 / scale)
    print(f"safe zone {label}: max {max_r:.1f}dp of 33dp allowed")
    assert max_r <= 33.0, (label, max_r)


def write_xml_vector(path, rows, view_w, view_h, width_dp, height_dp, translate, scale, mono=False):
    """Emit a VectorDrawable from a pixel grid: one path per color, 1-unit rects."""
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
    paths = []
    if mono:
        # one white path of only the silhouette cells; face cells stay transparent holes
        seen = set()
        parts = []
        for cells in groups.values():
            for (x, y) in cells:
                if (x, y) not in seen:
                    seen.add((x, y))
                    parts.append(f"M{x},{y}h1v1h-1z")
        paths.append(f'    <path android:fillColor="#FFFFFF" android:pathData="{"".join(parts)}" />')
    else:
        for col, cells in groups.items():
            d = "".join(f"M{x},{y}h1v1h-1z" for (x, y) in cells)
            paths.append(f'    <path android:fillColor="{col}" android:pathData="{d}" />')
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
    d = ImageDraw.Draw(im)
    rnd = random.Random(4)
    for _ in range(28):
        x, y = rnd.randrange(8, w - 8), rnd.randrange(8, h - 8)
        s = 3
        if not (w * 0.14 < x < w * 0.86 and h * 0.16 < y < h * 0.84):
            d.rectangle([x, y, x + s - 1, y + s - 1], fill=rgba(SLATE))
    body = with_rain(static_body_grid("idle"))
    mascot_scale = max(2, min(int(h * 0.62) // len(body), int(w * 0.36) // BODY_W))
    word_scale = max(2, min(int(h * 0.20) // WM_H, int(w * 0.44) // WM_W))
    word = grid_image(WORDMARK, GRID_PALETTE, word_scale)
    mascot = grid_image(body, GRID_PALETTE, mascot_scale)
    gap = max(16, h // 20)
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
    prev = canvas(1240, 640, BG)
    paste_grid(prev, full, 8, 270, 440)
    paste_grid(prev, body, 14, 830, 450)
    word = grid_image(WORDMARK, GRID_PALETTE, 9)
    prev.alpha_composite(word, ((prev.width - word.width) // 2, 20))
    prev.save(os.path.join(BRAND, "preview.png"))

    # master art
    logo_image(1024, word_scale=13, mascot_scale=19).save(os.path.join(BRAND, "str4tus-logo.png"))
    grid_image(full, GRID_PALETTE, 16).save(os.path.join(BRAND, "str4tus-mascot.png"))
    grid_image(WORDMARK, GRID_PALETTE, 12).save(os.path.join(BRAND, "str4tus-wordmark.png"))

    # play store and promo
    logo_image(512, word_scale=7, mascot_scale=9).save(os.path.join(ROOT, "app/src/main/ic_launcher-playstore.png"))
    logo_image(1080, word_scale=14, mascot_scale=20).save(os.path.join(BRAND, "str4tus-promo-1080.png"))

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
        widget_card(w, h).save(os.path.join(RES, "drawable-nodpi", name + ".webp"), "WEBP", quality=92, method=6)

    # launcher PNGs
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    fg_sizes = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    for d, s in densities.items():
        folder = os.path.join(RES, f"mipmap-{d}")
        os.makedirs(folder, exist_ok=True)
        make_launcher(s).save(os.path.join(folder, "ic_launcher.png"))
        make_launcher(s, round_icon=True).save(os.path.join(folder, "ic_launcher_round.png"))
        fs = fg_sizes[d]
        fg = make_foreground(fs)
        fg.save(os.path.join(folder, "ic_launcher_foreground.png"))
        check_safe_zone(fg, fs, f"foreground-{d}")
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

    # vector drawables for the selectable app icon previews and widgets (kept in sync with the grid)
    # 38x22 mascot scaled x2 = 76x44, centered in 108x108
    tx, ty = (108 - BODY_W * 2) // 2, (108 - BODY_H * 2) // 2
    os.makedirs(os.path.join(RES, "drawable"), exist_ok=True)
    for name in ("ic_fg_look_cloud", "ic_fg_cloud_light", "ic_fg_look_cloud_winter", "ic_fg_cloud_light_winter"):
        write_xml_vector(os.path.join(RES, "drawable", name + ".xml"), body, 108, 108, 108, 108, (tx, ty), 2)
    write_xml_vector(os.path.join(RES, "drawable", "ic_mono_look_cloud.xml"), body, 108, 108, 108, 108, (tx, ty), 2, mono=True)
    # notification icon: 48dp white-only with transparent face cut-outs, viewport 48x48
    write_xml_vector(os.path.join(RES, "drawable", "ic_stat.xml"), body, 48, 48, 48, 48,
                     ((48 - BODY_W) // 2, (48 - BODY_H) // 2), 1, mono=True)

    # Kotlin grid data (single source of truth for the in-app renderer)
    kt = os.path.join(ROOT, "app/src/main/java/app/str4tus/ui/components/Str4tusArtGrid.kt")
    with open(kt, "w", encoding="utf-8") as f:
        f.write("package app.str4tus.ui.components\n\n")
        f.write("// Generated by tools/branding/build_brand_assets.py. Do not edit by hand.\n\n")
        f.write("/** The str4tus pixel cloud body: 38x22 grid, outline included. K outline, W white, L pale ice, I ice, . transparent. */\n")
        f.write("internal val STR4TUS_BODY: List<String> = listOf(\n")
        for row in body:
            f.write(f'    "{row}",\n')
        f.write(")\n\n")
        f.write(f"internal const val STR4TUS_BODY_W = {BODY_W}\n")
        f.write(f"internal const val STR4TUS_BODY_H = {BODY_H}\n")
        f.write(f"internal const val STR4TUS_CANVAS_H = {CANVAS_H}\n")
        f.write(f"internal const val STR4TUS_OX = {OX}\n")
        f.write(f"internal const val STR4TUS_OY = {OY}\n\n")
        f.write("/** The heavy block pixel wordmark \"str4tus\" with its 1px slate drop shadow (W white, T slate). */\n")
        f.write("internal val STR4TUS_WORDMARK: List<String> = listOf(\n")
        for row in WORDMARK:
            f.write(f'    "{row}",\n')
        f.write(")\n")
    print("built body", BODY_W, BODY_H, "canvas h", CANVAS_H, "offsets", OX, OY, "wordmark", WM_W, WM_H)


if __name__ == "__main__":
    main()
