#!/usr/bin/env python3
"""Build Huni mascot and launcher assets from canonical transparent source art.

Run from the repository root:
    python3 branding/tools/build_assets.py
    python3 scripts/generate_launcher_icons.py

The current Huni wordmark is intentionally not generated or modified here.
"""
import math
import os
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "branding/source"
RES = ROOT / "app/src/main/res"
BRAND = ROOT / "branding"
POSES = (
    "singing",
    "happy",
    "curious",
    "sleeping",
    "surprised",
    "concerned",
    "thumbs-up",
)


def prepare_art(path: Path, size: int, pad_ratio: float = 0.055) -> Image.Image:
    """Trim transparent source padding and fit the complete art to a square canvas."""
    image = Image.open(path).convert("RGBA")
    bounds = image.getchannel("A").getbbox()
    if bounds is None:
        raise ValueError(f"Source artwork has no visible pixels: {path}")
    image = image.crop(bounds)
    target = max(1, round(size * (1 - 2 * pad_ratio)))
    scale = min(target / image.width, target / image.height)
    width = max(1, round(image.width * scale))
    height = max(1, round(image.height * scale))
    image = image.resize((width, height), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    canvas.alpha_composite(image, ((size - width) // 2, (size - height) // 2))
    return canvas


def make_background(size: int) -> Image.Image:
    """Current deep-plum Huni app-icon background with its restrained center glow."""
    image = Image.new("RGB", (size, size), (47, 31, 44))
    pixels = image.load()
    center = (size - 1) / 2
    maximum = math.hypot(center, center)
    for y in range(size):
        for x in range(size):
            distance = math.hypot(x - center, y - center) / maximum
            blend = max(0.0, min(1.0, (distance - 0.10) / 0.83))
            blend = blend * blend * (3 - 2 * blend)
            ring = math.exp(-((distance - 0.67) / 0.055) ** 2)
            pixels[x, y] = (
                round(73 + (37 - 73) * blend + 9 * ring),
                round(49 + (24 - 49) * blend + 7 * ring),
                round(69 + (37 - 69) * blend + 10 * ring),
            )
    return image


def rounded_mask(size: int, radius_ratio: float = 0.225) -> Image.Image:
    scale = 4
    mask = Image.new("L", (size * scale, size * scale), 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, size * scale - 1, size * scale - 1),
        radius=round(size * scale * radius_ratio),
        fill=255,
    )
    return mask.resize((size, size), Image.Resampling.LANCZOS)


def circle_mask(size: int) -> Image.Image:
    scale = 4
    mask = Image.new("L", (size * scale, size * scale), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size * scale - 1, size * scale - 1), fill=255)
    return mask.resize((size, size), Image.Resampling.LANCZOS)


def fit_foreground(size: int, art: Image.Image, width_ratio: float) -> Image.Image:
    bounds = art.getchannel("A").getbbox()
    if bounds is None:
        raise ValueError("Launcher art has no visible pixels")
    art = art.crop(bounds)
    target = round(size * width_ratio)
    scale = min(target / art.width, target / art.height)
    width = max(1, round(art.width * scale))
    height = max(1, round(art.height * scale))
    art = art.resize((width, height), Image.Resampling.LANCZOS)
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    layer.alpha_composite(art, ((size - width) // 2, (size - height) // 2 + round(size * 0.015)))
    return layer


def monochrome(size: int, art: Image.Image, width_ratio: float) -> Image.Image:
    foreground = fit_foreground(size, art, width_ratio)
    alpha = foreground.getchannel("A")
    mark = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    mark.putalpha(alpha)
    return mark


def legacy_icon(size: int, background: Image.Image, foreground: Image.Image, circular: bool) -> Image.Image:
    canvas = background.convert("RGBA")
    canvas.alpha_composite(foreground)
    expanded = round(size * 1.5)
    canvas = canvas.resize((expanded, expanded), Image.Resampling.LANCZOS)
    offset = (expanded - size) // 2
    icon = canvas.crop((offset, offset, offset + size, offset + size))
    icon.putalpha(circle_mask(size) if circular else rounded_mask(size))
    return icon


def save_png(image: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, "PNG", optimize=True, compress_level=9)


def main() -> None:
    mascot_dir = BRAND / "mascot"
    resource_dir = RES / "drawable-nodpi"
    mascot_dir.mkdir(parents=True, exist_ok=True)
    resource_dir.mkdir(parents=True, exist_ok=True)

    mascots: dict[str, Image.Image] = {}
    expected_brand_files: set[Path] = set()
    expected_resource_files: set[Path] = set()
    for pose in POSES:
        art = prepare_art(SRC / f"huni-mascot-{pose}.png", 512)
        mascots[pose] = art
        brand_path = mascot_dir / f"huni-mascot-{pose}.png"
        resource_path = resource_dir / f"huni_mascot_{pose.replace('-', '_')}.png"
        save_png(art, brand_path)
        save_png(art, resource_path)
        expected_brand_files.add(brand_path)
        expected_resource_files.add(resource_path)

    # Remove only obsolete Huni expression exports; app_logo remains used by Wrapped.
    for directory, expected, pattern in (
        (mascot_dir, expected_brand_files, "huni-mascot-*.png"),
        (resource_dir, expected_resource_files, "huni_mascot_*.png"),
    ):
        for path in directory.glob(pattern):
            if path not in expected:
                path.unlink()
    save_png(mascots["singing"], resource_dir / "app_logo.png")
    (resource_dir / "huni_avatar.png").unlink(missing_ok=True)
    (RES / "drawable/ic_launcher_static_foreground.png").unlink(missing_ok=True)

    launcher_art = prepare_art(SRC / "huni-launcher-mark.png", 1024)
    save_png(launcher_art, ROOT / "scripts/assets/huni_bird_transparent.png")

    background = make_background(1024).convert("RGBA")
    foreground = fit_foreground(1024, launcher_art, 0.70)
    hero = background.copy()
    hero.alpha_composite(foreground)
    rounded = hero.copy()
    rounded.putalpha(rounded_mask(1024))
    save_png(rounded.resize((512, 512), Image.Resampling.LANCZOS), BRAND / "app-icon/huni-app-icon-512.png")
    save_png(rounded.resize((512, 512), Image.Resampling.LANCZOS), ROOT / "assets/ic_launcher-playstore.png")
    save_png(rounded.resize((512, 512), Image.Resampling.LANCZOS), ROOT / "app/src/main/ic_launcher-playstore.png")
    save_png(fit_foreground(432, launcher_art, 0.66), BRAND / "app-icon/huni-adaptive-foreground.png")
    save_png(make_background(432), BRAND / "app-icon/huni-adaptive-background.png")

    densities = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}
    for density, scale in densities.items():
        directory = RES / f"mipmap-{density}"
        directory.mkdir(parents=True, exist_ok=True)
        foreground_size = round(108 * scale)
        icon_size = round(48 * scale)
        icon_background = make_background(foreground_size).convert("RGBA")
        icon_foreground = fit_foreground(foreground_size, launcher_art, 0.66)
        save_png(icon_background, directory / "ic_launcher_background.png")
        save_png(icon_foreground, directory / "ic_launcher_foreground.png")
        save_png(legacy_icon(icon_size, icon_background, icon_foreground, False), directory / "ic_launcher.png")
        save_png(legacy_icon(icon_size, icon_background, icon_foreground, True), directory / "ic_launcher_round.png")
        save_png(monochrome(foreground_size, launcher_art, 0.66), directory / "ic_launcher_monochrome.png")

    print(f"Built {len(POSES)} mascot poses, default/adaptive launcher resources, and store icon.")
    print("The current Huni wordmark was left unchanged.")


if __name__ == "__main__":
    main()
