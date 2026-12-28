#!/usr/bin/env python3
"""Generate palette-matched Huni adaptive icons from native vector artwork.

The adaptive and themed icon layers are Android VectorDrawables generated from
Huni's inline-SVG geometry. Existing mipmap IDs and launcher aliases stay stable.
"""

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
PALETTES = {
    "amber": "#FFB52E",
    "violet": "#A78BFA",
    "green": "#6FD98C",
    "maroon": "#E5707E",
    "ocean": "#6CB8FF",
    "teal": "#4FD6C8",
    "rose": "#FF8FB8",
    "orange": "#FF9C86",
    "indigo": "#8C9EFF",
    "slate": "#CBD5E1",
}
# 0.9.35 accents: exact picker swatch colour plus a darker adaptive background.
NEW_PALETTES = {
    "huni": ("#C4530F", "#8E3E12"),
    "clay": ("#A4493D", "#7C372F"),
    "forest": ("#3F6B4F", "#345342"),
    "ocean": ("#2F5D7C", "#274D66"),
    "plum": ("#6D4C7D", "#573D63"),
    "graphite": ("#3D4451", "#313741"),
}
PLUM = "#241B2F"
CREAM = "#FFF4E6"
BEAK = "#FFB52E"

BODY = "M5,100 C5,46 24,24 50,24 C76,24 95,46 95,100 Z"
CREST = "M48,26 C40,14 50,4 62,8 C54,12 55,18 58,26 Z"
BEAK_PATH = "M42,68 Q50,63 58,68 L50,81 Z"
EYES_OPEN = (
    f'<path android:fillColor="{CREAM}" android:pathData="M11,56 a19,19 0,1 0,38,0 a19,19 0,1 0,-38,0 M51,56 a19,19 0,1 0,38,0 a19,19 0,1 0,-38,0" />'
    f'<path android:fillColor="{PLUM}" android:pathData="M19,55 a11,11 0,1 0,22,0 a11,11 0,1 0,-22,0 M59,55 a11,11 0,1 0,22,0 a11,11 0,1 0,-22,0" />'
    '<path android:fillColor="#FFFFFFFF" android:pathData="M30,51 a4,4 0,1 0,8,0 a4,4 0,1 0,-8,0 M70,51 a4,4 0,1 0,8,0 a4,4 0,1 0,-8,0" />'
)
EYES_CLOSED = (
    f'<path android:fillColor="@android:color/transparent" android:strokeColor="{PLUM}" android:strokeWidth="5" android:strokeLineCap="round" android:pathData="M20,58 Q30,44 40,58 M60,58 Q70,44 80,58" />'
)


def vector(body_color: str, expression: str = "open", background: str | None = None, safe: bool = False) -> str:
    background_path = f'<path android:fillColor="{background}" android:pathData="M0,0 H100 V100 H0 Z" />' if background else ""
    group_open = '<group android:scaleX="0.66" android:scaleY="0.66" android:translateX="17" android:translateY="17">' if safe else ""
    group_close = "</group>" if safe else ""
    eyes = EYES_CLOSED if expression == "closed" else EYES_OPEN
    content = f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="100" android:viewportHeight="100">
    {background_path}
    {group_open}
    <path android:fillColor="{body_color}" android:pathData="{BODY}" />
    <path android:fillColor="{body_color}" android:pathData="{CREST}" />
    {eyes}
    <path android:fillColor="{BEAK}" android:pathData="{BEAK_PATH}" />
    {group_close}
</vector>
'''
    return "\n".join(line.rstrip() for line in content.splitlines()) + "\n"


def monochrome_vector() -> str:
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="100" android:viewportHeight="100">
    <group android:scaleX="0.66" android:scaleY="0.66" android:translateX="17" android:translateY="17">
        <path android:fillColor="#FFFFFFFF" android:pathData="{BODY}" />
        <path android:fillColor="#FFFFFFFF" android:pathData="{CREST}" />
        <path android:fillColor="#FFFFFFFF" android:pathData="{BEAK_PATH}" />
    </group>
</vector>
'''


def write(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")


def update_adaptive_resources() -> None:
    for directory in (RES / "mipmap-anydpi-v26", RES / "mipmap-anydpi-v33"):
        for path in directory.glob("ic_launcher*.xml"):
            text = path.read_text(encoding="utf-8")
            text = text.replace("@mipmap/ic_launcher_foreground", "@drawable/ic_launcher_foreground")
            text = text.replace("@mipmap/ic_launcher_monochrome", "@drawable/ic_launcher_monochrome")
            for name in PALETTES:
                text = text.replace(f"@mipmap/launcher_icon_{name}_foreground", f"@drawable/launcher_icon_{name}_foreground")
                text = text.replace(f"@mipmap/launcher_icon_{name}_monochrome", f"@drawable/launcher_icon_{name}_monochrome")
            write(path, text)


def write_adaptive_icon(name: str) -> None:
    for directory, themed in ((RES / "mipmap-anydpi-v26", False), (RES / "mipmap-anydpi-v33", True)):
        monochrome = f'\n    <monochrome android:drawable="@drawable/launcher_icon_{name}_monochrome" />' if themed else ""
        content = f'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/launcher_icon_{name}_background" />
    <foreground android:drawable="@drawable/launcher_icon_{name}_foreground" />{monochrome}
</adaptive-icon>
'''
        write(directory / f"ic_launcher_{name}.xml", content)
        write(directory / f"ic_launcher_{name}_round.xml", content)


def main() -> None:
    # Replace all twelve stable avatar resources with the same bird illustration.
    avatars = {
        "amber": ("#F27A22", "open"), "violet": ("#A78BFA", "closed"),
        "green": ("#6FD98C", "closed"), "maroon": ("#E5707E", "open"),
        "ocean": ("#6CB8FF", "open"), "teal": ("#4FD6C8", "open"),
        "rose": ("#FF8FB8", "closed"), "orange": ("#FF9C86", "open"),
        "indigo": ("#8C9EFF", "open"), "slate": ("#CBD5E1", "open"),
        "mint": ("#6FD9AE", "closed"), "coral": ("#FF9C86", "closed"),
    }
    for name, (color, expression) in avatars.items():
        write(RES / f"drawable/avatar_{name}.xml", vector(color, expression, background=PLUM))

    mascots = {
        "happy": ("#F27A22", "open"), "curious": ("#F27A22", "open"),
        "singing": ("#F27A22", "closed"), "sleeping": ("#F27A22", "closed"),
        "surprised": ("#F27A22", "open"), "concerned": ("#F27A22", "closed"),
        "thumbs_up": ("#F27A22", "open"),
    }
    for name, (color, expression) in mascots.items():
        write(RES / f"drawable/huni_bird_{name}.xml", vector(color, expression, background=PLUM))

    # Default adaptive layers and Android 13 themed silhouette.
    write(RES / "drawable/ic_launcher_foreground.xml", vector("#F27A22", "open", safe=True))
    write(RES / "drawable/ic_launcher_monochrome.xml", monochrome_vector())

    # Palette-matched vector foregrounds retain the plum background and match
    # the selected Appearance accent on the bird itself.
    for name, color in PALETTES.items():
        write(RES / f"drawable/launcher_icon_{name}_foreground.xml", vector(color, "open", safe=True))
        write(RES / f"drawable/launcher_icon_{name}_monochrome.xml", monochrome_vector())

    for name, (color, background) in NEW_PALETTES.items():
        write(RES / f"drawable/launcher_icon_{name}_foreground.xml", vector(color, "open", safe=True))
        write(RES / f"drawable/launcher_icon_{name}_monochrome.xml", monochrome_vector())
        write(
            RES / f"drawable/launcher_icon_{name}_background.xml",
            f'''<?xml version="1.0" encoding="utf-8"?>\n<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n    <solid android:color="{background}" />\n</shape>\n''',
        )
        write_adaptive_icon(name)

    update_adaptive_resources()
    print(f"Generated {len(avatars)} avatar vectors, {len(mascots)} mascot vectors, and {len(PALETTES) + len(NEW_PALETTES) + 1} adaptive icon layers.")


if __name__ == "__main__":
    main()
