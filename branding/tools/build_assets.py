#!/usr/bin/env python3
"""Build Huni mascot and default launcher assets from the canonical source art.

Inputs live in branding/source/. Run from the repository root:
    python3 branding/tools/build_assets.py
    python3 scripts/generate_launcher_icons.py
"""
import math
import os
from collections import deque

from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = f"{ROOT}/branding/source"
RES = f"{ROOT}/app/src/main/res"
BRAND = f"{ROOT}/branding"


def remove_white_bg(path, out_path, size=512, pad_ratio=0.04):
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    px = img.load()
    seen = bytearray(w * h)
    q = deque()

    def is_bg(x, y):
        r, g, b, a = px[x, y]
        return r > 242 and g > 242 and b > 242

    for x in range(w):
        for y in (0, h - 1):
            if is_bg(x, y) and not seen[y * w + x]:
                seen[y * w + x] = 1
                q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            if is_bg(x, y) and not seen[y * w + x]:
                seen[y * w + x] = 1
                q.append((x, y))
    while q:
        x, y = q.popleft()
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h and not seen[ny * w + nx] and is_bg(nx, ny):
                seen[ny * w + nx] = 1
                q.append((nx, ny))

    # Closed white gaps (such as the space under the headphone band) are background too.
    for sy in range(h):
        for sx in range(w):
            if seen[sy * w + sx]:
                continue
            r, g, b, _ = px[sx, sy]
            if not (r > 240 and g > 240 and b > 240):
                continue
            qq = deque([(sx, sy)])
            seen[sy * w + sx] = 2
            comp = []
            while qq:
                cx, cy = qq.popleft()
                comp.append((cx, cy))
                for nx, ny in ((cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)):
                    if 0 <= nx < w and 0 <= ny < h and not seen[ny * w + nx]:
                        r2, g2, b2, _ = px[nx, ny]
                        if r2 > 240 and g2 > 240 and b2 > 240:
                            seen[ny * w + nx] = 2
                            qq.append((nx, ny))
            value = 1 if len(comp) > 1000 else 0
            for cx, cy in comp:
                seen[cy * w + cx] = value

    # Turn the anti-aliased white fringe around the artwork into soft transparency.
    near = bytearray(w * h)
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if seen[y * w + x]:
                continue
            for dy in (-2, -1, 0, 1, 2):
                for dx in (-2, -1, 0, 1, 2):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and seen[ny * w + nx]:
                        near[y * w + x] = 1
                        break
                if near[y * w + x]:
                    break
    for y in range(h):
        for x in range(w):
            if seen[y * w + x]:
                px[x, y] = (0, 0, 0, 0)
            elif near[y * w + x]:
                r, g, b, _ = px[x, y]
                low = min(r, g, b)
                alpha = max(0.0, min(1.0, (255.0 - low) / 150.0))
                if alpha < 0.99:
                    if alpha <= 0.01:
                        px[x, y] = (0, 0, 0, 0)
                    else:
                        nr = int(max(0, min(255, round((r - 255.0 * (1.0 - alpha)) / alpha))))
                        ng = int(max(0, min(255, round((g - 255.0 * (1.0 - alpha)) / alpha))))
                        nb = int(max(0, min(255, round((b - 255.0 * (1.0 - alpha)) / alpha))))
                        px[x, y] = (nr, ng, nb, int(round(alpha * 255)))

    bbox = img.getbbox()
    img = img.crop(bbox)
    iw, ih = img.size
    side = int(max(iw, ih) * (1 + 2 * pad_ratio))
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    img = img.resize(
        (max(1, round(iw * side / max(iw, ih))), max(1, round(ih * side / max(iw, ih)))),
        Image.LANCZOS,
    )
    canvas.alpha_composite(img, ((side - img.width) // 2, (side - img.height) // 2))
    canvas = canvas.resize((size, size), Image.LANCZOS)
    canvas.save(out_path, "PNG")
    return canvas


def make_background(size):
    # Deep plum with a soft lighter center disc and one subtle ring.
    img = Image.new("RGB", (size, size), (47, 31, 44))
    px = img.load()
    cx = cy = (size - 1) / 2
    maxd = math.hypot(cx, cy)
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - cx, y - cy) / maxd
            t = max(0.0, min(1.0, (d - 0.10) / 0.83))
            t = t * t * (3 - 2 * t)
            r = round(73 + (37 - 73) * t)
            g = round(49 + (24 - 49) * t)
            b = round(69 + (36 - 69) * t)
            ring = math.exp(-((d - 0.67) / 0.055) ** 2)
            px[x, y] = (
                min(255, round(r + 9 * ring)),
                min(255, round(g + 7 * ring)),
                min(255, round(b + 10 * ring)),
            )
    return img


def rounded_mask(size, radius_ratio=0.225):
    s = size * 4
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, s - 1, s - 1), radius=int(s * radius_ratio), fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def circle_mask(size):
    s = size * 4
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, s - 1, s - 1), fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def paste_centered(canvas, art, width_ratio):
    target = round(canvas.width * width_ratio)
    scale = min(target / art.width, target / art.height)
    w = max(1, round(art.width * scale))
    h = max(1, round(art.height * scale))
    art = art.resize((w, h), Image.LANCZOS)
    canvas.alpha_composite(art, ((canvas.width - w) // 2, (canvas.height - h) // 2 + round(canvas.height * 0.015)))


def make_foreground(size, mascot, width_ratio=0.50):
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    art = mascot.copy()
    bbox = art.getbbox()
    if bbox:
        art = art.crop(bbox)
    paste_centered(layer, art, width_ratio)
    return layer


def make_monochrome(size, mascot, width_ratio=0.50):
    art = mascot.copy()
    bbox = art.getbbox()
    if bbox:
        art = art.crop(bbox)
    target = round(size * width_ratio)
    scale = min(target / art.width, target / art.height)
    w = max(1, round(art.width * scale))
    h = max(1, round(art.height * scale))
    art = art.resize((w, h), Image.LANCZOS)
    alpha = art.getchannel("A")
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    white = Image.new("RGBA", (w, h), (255, 255, 255, 255))
    layer.paste(white, ((size - w) // 2, (size - h) // 2), alpha)
    return layer


def make_legacy_icon(size, background, foreground, round_icon=False):
    composed = background.copy()
    composed.alpha_composite(foreground)
    side = round(size * 1.5)
    big = composed.resize((side, side), Image.LANCZOS)
    x = (side - size) // 2
    icon = big.crop((x, x, x + size, x + size))
    icon.putalpha(rounded_mask(size) if not round_icon else circle_mask(size))
    return icon


def main():
    os.makedirs(f"{BRAND}/mascot", exist_ok=True)
    os.makedirs(f"{BRAND}/app-icon", exist_ok=True)
    os.makedirs(f"{RES}/drawable-nodpi", exist_ok=True)
    mascots = {}
    for key in ("singing", "sleeping", "curious"):
        m = remove_white_bg(f"{SRC}/huni-mascot-{key}.png", f"{BRAND}/mascot/huni-mascot-{key}.png")
        m.save(f"{RES}/drawable-nodpi/huni_mascot_{key}.png")
        mascots[key] = m
        print("mascot:", key, m.size)

    for old in ("happy", "surprised", "concerned"):
        for path in (f"{BRAND}/mascot/huni-mascot-{old}.png", f"{RES}/drawable-nodpi/huni_mascot_{old}.png"):
            if os.path.exists(path):
                os.remove(path)

    mascots["singing"].save(f"{RES}/drawable-nodpi/app_logo.png")
    mascots["singing"].save(f"{RES}/drawable-nodpi/huni_avatar.png")

    hero_bg = make_background(1024).convert("RGBA")
    hero_fg = make_foreground(1024, mascots["singing"], 0.66)
    hero = hero_bg.copy()
    hero.alpha_composite(hero_fg)
    rounded = hero.copy()
    rounded.putalpha(rounded_mask(1024))
    rounded.resize((512, 512), Image.LANCZOS).save(f"{BRAND}/app-icon/huni-app-icon-512.png")
    rounded.resize((512, 512), Image.LANCZOS).save(f"{ROOT}/assets/ic_launcher-playstore.png")
    rounded.resize((512, 512), Image.LANCZOS).save(f"{ROOT}/app/src/main/ic_launcher-playstore.png")
    hero.resize((432, 432), Image.LANCZOS).save(f"{BRAND}/app-icon/huni-adaptive-foreground.png")
    make_background(432).save(f"{BRAND}/app-icon/huni-adaptive-background.png")

    densities = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
    for name, scale in densities.items():
        directory = f"{RES}/mipmap-{name}"
        os.makedirs(directory, exist_ok=True)
        fg_size = round(108 * scale)
        legacy_size = round(48 * scale)
        bg = make_background(fg_size).convert("RGBA")
        fg = make_foreground(fg_size, mascots["singing"], 0.50)
        bg.save(f"{directory}/ic_launcher_background.png")
        fg.save(f"{directory}/ic_launcher_foreground.png")
        make_legacy_icon(legacy_size, bg, fg, False).save(f"{directory}/ic_launcher.png")
        make_legacy_icon(legacy_size, bg, fg, True).save(f"{directory}/ic_launcher_round.png")
        make_monochrome(fg_size, mascots["singing"], 0.50).save(f"{directory}/ic_launcher_monochrome.png")

    mascots["singing"].save(f"{ROOT}/scripts/assets/huni_bird_transparent.png")
    print("done")


if __name__ == "__main__":
    main()
