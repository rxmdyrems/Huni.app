#!/usr/bin/env python3
"""Build Huni brand assets from generated mascot art + Fredoka font.

Usage: python3 branding/tools/build_assets.py
Inputs: mascot source images and static Fredoka fonts passed through env vars
HUNI_BRAND_SRC (default /tmp/huni-brand).
"""
import os
import shutil
from collections import deque

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
BRAND = os.environ.get("HUNI_BRAND_SRC", "/tmp/huni-brand")
RES = f"{ROOT}/app/src/main/res"
FONT_BOLD = f"{BRAND}/fonts/Fredoka-Bold.ttf"

CHARCOAL = (20, 17, 24)
ORANGE = (245, 130, 42)
CREAM = (255, 241, 224)
PURPLE = (33, 22, 39)


def remove_white_bg(path, out_path, size=512, pad_ratio=0.04):
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    px = img.load()
    seen = bytearray(w * h)
    q = deque()

    def is_bg(x, y):
        r, g, b, a = px[x, y]
        return r > 232 and g > 232 and b > 232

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
    for y in range(h):
        for x in range(w):
            if seen[y * w + x]:
                r, g, b, _ = px[x, y]
                px[x, y] = (r, g, b, 0)
    bbox = img.getbbox()
    img = img.crop(bbox)
    iw, ih = img.size
    side = int(max(iw, ih) * (1 + 2 * pad_ratio))
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    img = img.resize((int(iw * side / max(iw, ih)), int(ih * side / max(iw, ih))), Image.LANCZOS)
    canvas.paste(img, ((side - img.width) // 2, (side - img.height) // 2), img)
    canvas = canvas.resize((size, size), Image.LANCZOS)
    canvas.save(out_path, "PNG")
    return canvas


def rounded_mask(size, radius_ratio=0.22):
    mask = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(mask)
    s = size * 4
    d.rounded_rectangle((0, 0, s - 1, s - 1), radius=int(s * radius_ratio), fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def circle_mask(size):
    mask = Image.new("L", (size * 4, size * 4), 0)
    d = ImageDraw.Draw(mask)
    s = size * 4
    d.ellipse((0, 0, s - 1, s - 1), fill=255)
    return mask.resize((size, size), Image.LANCZOS)


def char_bg(size):
    """Deep charcoal background with a warm orange glow."""
    base = Image.new("RGBA", (size, size), CHARCOAL + (255,))
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    cx, cy = size * 0.5, size * 0.62
    max_r = size * 0.78
    for i in range(36, 0, -1):
        t = i / 36.0
        r = max_r * t
        alpha = int(120 * (1 - t) ** 2)
        gd.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(245, 120, 30, alpha))
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.06))
    base.alpha_composite(glow)
    return base


def head_crop(mascot, ratio=0.56, top_shift=-0.03):
    """Crop a square close-up around the mascot's head/headphones."""
    mw, mh = mascot.size
    side = int(mw * ratio)
    cx = mw * 0.5
    top = int(-mh * top_shift)
    box = (int(cx - side / 2), max(0, top), int(cx - side / 2) + side, max(0, top) + side)
    return mascot.crop(box)


def paste_fit(canvas, art, y_shift=0.0, width_ratio=0.80):
    size = canvas.size[0]
    target = int(size * width_ratio)
    art = art.copy()
    art.thumbnail((target, target), Image.LANCZOS)
    x = (canvas.width - art.width) // 2
    y = (canvas.height - art.height) // 2 + int(y_shift * size)
    canvas.alpha_composite(art, (x, y))


def note_badge(size, color=ORANGE, outline=PURPLE):
    """Small paired music note used as a brand accent."""
    s = size * 4
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    lw = int(s * 0.075)
    for cx, cy in ((s * 0.30, s * 0.76), (s * 0.70, s * 0.66)):
        rx, ry = s * 0.15, s * 0.115
        d.ellipse((cx - rx - lw, cy - ry - lw, cx + rx + lw, cy + ry + lw), fill=outline)
        d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), fill=color)
    for x in (s * 0.42, s * 0.82):
        d.line((x, s * 0.16, x, s * 0.72), fill=outline, width=int(lw * 2.1))
        d.line((x, s * 0.16, x, s * 0.72), fill=color, width=lw)
    d.polygon([(s * 0.36, s * 0.10), (s * 0.88, s * 0.0), (s * 0.88, s * 0.16), (s * 0.36, s * 0.26)], fill=outline)
    d.polygon([(s * 0.40, s * 0.145), (s * 0.84, s * 0.055), (s * 0.84, s * 0.14), (s * 0.40, s * 0.23)], fill=color)
    return img.resize((size, size), Image.LANCZOS)


def head_badge(mascot_head, size):
    """Circular cream disc holding the mascot head, used in the app icon."""
    disc = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(disc)
    d.ellipse((0, 0, size - 1, size - 1), fill=(255, 236, 214, 255))
    art = mascot_head.copy()
    target = int(size * 1.06)
    art.thumbnail((target, target), Image.LANCZOS)
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    layer.alpha_composite(art, ((size - art.width) // 2, int(size * 0.01) + (size - art.height) // 2))
    inner = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(inner).ellipse(
        (size * 4 * 0.05, size * 4 * -0.04, size * 4 * 0.95, size * 4 * 0.87), fill=255
    )
    layer.putalpha(Image.composite(layer.getchannel("A"), Image.new("L", (size, size), 0), inner.resize((size, size), Image.LANCZOS)))
    disc.alpha_composite(layer)
    return disc


def make_legacy_icon(mascot_head, size, round_icon=False):
    icon = char_bg(size)
    badge_size = int(size * 0.74)
    badge = head_badge(mascot_head, badge_size)
    icon.alpha_composite(badge, ((size - badge_size) // 2, int(size * 0.14)))
    if not round_icon:
        note = note_badge(int(size * 0.22))
        icon.alpha_composite(note, (int(size * 0.70), int(size * 0.06)))
    icon.putalpha(rounded_mask(size) if not round_icon else circle_mask(size))
    return icon


def render_wordmark(text="Huni", dark_text=False, size=(1400, 520)):
    scale = 3
    W, H = size[0] * scale, size[1] * scale
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    font = ImageFont.truetype(FONT_BOLD, int(H * 0.72))
    fill = PURPLE if dark_text else CREAM
    outline = PURPLE if dark_text else (33, 22, 39)
    stroke = int(H * 0.052)
    bbox = d.textbbox((0, 0), text, font=font, stroke_width=stroke)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    x = int(W * 0.40 - tw / 2)
    y = int(H * 0.54 - th / 2) - bbox[1]
    d.text((x + int(H * 0.02), y + int(H * 0.025)), text, font=font, fill=(10, 8, 12, 90), stroke_width=stroke, stroke_fill=(10, 8, 12, 90))
    d.text((x, y), text, font=font, fill=fill, stroke_width=stroke, stroke_fill=outline)
    badge = note_badge(int(H * 0.34))
    img.alpha_composite(badge, (x + tw - int(H * 0.03), int(H * 0.05)))
    return img.resize(size, Image.LANCZOS)


def make_monochrome(mascot_head, size):
    art = mascot_head.copy()
    target = int(size * 0.60)
    art.thumbnail((target, target), Image.LANCZOS)
    alpha = art.getchannel("A").point(lambda v: 255 if v > 40 else 0)
    mask = Image.new("L", (size, size), 0)
    mask.paste(alpha, ((size - art.width) // 2, (size - art.height) // 2))
    out = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    white = Image.new("RGBA", (size, size), (255, 255, 255, 255))
    out.paste(white, (0, 0), mask)
    return out


def main():
    os.makedirs(f"{BRAND}/out/mascot", exist_ok=True)
    # 1. Mascots. Optional extra expressions are picked up when present.
    mascots = {}
    for key in ("singing", "happy", "curious", "sleeping", "surprised", "concerned"):
        src = f"{BRAND}/mascot_{key}.jpg"
        if os.path.exists(src):
            out = f"{BRAND}/out/mascot/mascot-{key}.png"
            mascots[key] = remove_white_bg(src, out)
            print("mascot:", key, mascots[key].size)
    singing = mascots["singing"]
    happy = mascots["happy"]

    # 2. App drawables
    nodpi = f"{RES}/drawable-nodpi"
    for key, img in mascots.items():
        img.save(f"{nodpi}/huni_mascot_{key}.png")
    singing.save(f"{nodpi}/app_logo.png")
    happy.resize((512, 512), Image.LANCZOS).save(f"{nodpi}/huni_avatar.png")

    # 3. Launcher icons
    head = head_crop(singing, ratio=0.56, top_shift=-0.03)
    head.save(f"{BRAND}/out/mascot/app-icon-head.png")
    densities = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
    for name, scale in densities.items():
        d = f"{RES}/mipmap-{name}"
        legacy = int(48 * scale)
        fg = int(108 * scale)
        make_legacy_icon(head, legacy, False).save(f"{d}/ic_launcher.png")
        make_legacy_icon(head, legacy, True).save(f"{d}/ic_launcher_round.png")
        foreground = Image.new("RGBA", (fg, fg), (0, 0, 0, 0))
        badge_size = int(fg * 0.56)
        foreground.alpha_composite(head_badge(head, badge_size), ((fg - badge_size) // 2, (fg - badge_size) // 2))
        foreground.save(f"{d}/ic_launcher_foreground.png")
        char_bg(fg).convert("RGB").save(f"{d}/ic_launcher_background.png")
        make_monochrome(head, fg).save(f"{d}/ic_launcher_monochrome.png")
        print("icons:", name, legacy, fg)

    # Play Store icon
    store = char_bg(512)
    store.alpha_composite(head_badge(head, 384), (64, 74))
    store.alpha_composite(note_badge(110), (352, 30))
    store.convert("RGB").save(f"{ROOT}/assets/ic_launcher-playstore.png")

    # 4. Branding folder (docs + GitHub assets)
    for sub in ("mascot", "wordmark", "app-icon", "palette"):
        os.makedirs(f"{ROOT}/branding/{sub}", exist_ok=True)
    for key, img in mascots.items():
        img.save(f"{ROOT}/branding/mascot/huni-mascot-{key}.png")
    render_wordmark().save(f"{ROOT}/branding/wordmark/huni-wordmark-cream.png")
    render_wordmark(dark_text=True).save(f"{ROOT}/branding/wordmark/huni-wordmark-dark.png")
    store.save(f"{ROOT}/branding/app-icon/huni-app-icon-512.png")
    fg_big = Image.new("RGBA", (432, 432), (0, 0, 0, 0))
    fg_big.alpha_composite(head_badge(head, 242), (95, 95))
    fg_big.save(f"{ROOT}/branding/app-icon/huni-adaptive-foreground.png")
    char_bg(432).save(f"{ROOT}/branding/app-icon/huni-adaptive-background.png")
    sw = Image.new("RGB", (1400, 420), (18, 16, 20))
    sd = ImageDraw.Draw(sw)
    colors = [("Deep charcoal", "#141118"), ("Near black", "#0C0B0F"), ("Warm orange", "#F5822A"),
              ("Cream", "#FFF1E0"), ("Dark purple", "#3B2B52"), ("Soft purple", "#6B5786")]
    f = ImageFont.truetype(FONT_BOLD, 30)
    for i, (label, hexv) in enumerate(colors):
        x = 40 + i * 225
        sd.rounded_rectangle((x, 60, x + 190, 250), radius=36, fill=hexv, outline="#3A3340", width=3)
        sd.text((x + 4, 280), label, font=f, fill="#FFF1E0")
        sd.text((x + 4, 322), hexv, font=ImageFont.truetype(FONT_BOLD, 26), fill="#B9B2C2")
    sw.save(f"{ROOT}/branding/palette/huni-brand-palette.png")
    print("done")


if __name__ == "__main__":
    main()
