# Huni Brand Assets

Official visual identity for Huni (v0.9.25 update). All assets are individual files; the complete brand sheet is not used in the app.

## Folder layout

| Path | Contents |
| --- | --- |
| `source/` | Canonical 1024×1024 source artwork for the three mascot poses: `huni-mascot-singing.png`, `huni-mascot-sleeping.png`, `huni-mascot-curious.png` |
| `mascot/` | Transparent 512×512 mascot PNGs: `huni-mascot-singing.png`, `huni-mascot-sleeping.png`, `huni-mascot-curious.png` |
| `wordmark/` | `huni-wordmark.svg` (the official wordmark used by the app), plus older `huni-wordmark-cream.png` and `huni-wordmark-dark.png` samples |
| `app-icon/` | `huni-app-icon-512.png`, `huni-adaptive-foreground.png` (432×432), `huni-adaptive-background.png` (432×432) |
| `palette/` | `huni-brand-palette.png` colour swatch |
| `icons/` | Music and UI vector icons used by the app (music note, home, search, library, settings, download, queue, favorite, playback controls, shuffle, repeat, mic, equalizer). Styled with the palette at runtime. |
| `tools/build_assets.py` | Rebuilds mascots and default launcher icons from `source/`; run `scripts/generate_launcher_icons.py` for palette-matched icons |

Android resources live in:

- `app/src/main/res/drawable-nodpi/huni_mascot_*.png` (also `app_logo.png`, `huni_avatar.png`)
- `app/src/main/res/drawable/huni_wordmark.xml` (vector drawable converted from `branding/wordmark/huni-wordmark.svg`)
- `app/src/main/res/mipmap-*/ic_launcher*.png` (legacy, round, adaptive foreground/background, monochrome for mdpi–xxxhdpi)
- `app/src/main/res/font/fredoka_{medium,semibold,bold}.ttf`

## Official palette

| Token | Hex | Use |
| --- | --- | --- |
| Deep charcoal | `#141118` | Dark background |
| Near black | `#0C0B0F` | Pure-black surfaces |
| Charcoal surface | `#1A171F` | Dark surface |
| Charcoal raised | `#27222F` | Dark raised cards |
| Warm orange | `#F5822A` | Primary accent (dark) |
| Warm orange deep | `#D9610F` | Primary accent (light) |
| Orange soft | `#FFD9B8` | Soft containers (light) |
| Cream | `#FFF1E0` | Text and details on dark |
| Soft purple | `#6B5786` | Tertiary accent (light) |
| Dark purple | `#3B2B52` | Tertiary container (dark) |

The same tokens are defined in `app/src/main/kotlin/com/metrolist/music/ui/theme/Theme.kt` (`HuniBrandColors`).

## Mascot poses and mapping

| Pose | Asset | Where it is used |
| --- | --- | --- |
| Singing / flying | `huni_mascot_singing.png` | Active playback, Home, player, onboarding welcome/finish, login, loading, update dialog, Settings, success states |
| Sleeping | `huni_mascot_sleeping.png` | Idle, empty lists, paused player |
| Curious / pointing | `huni_mascot_curious.png` | Discovery and search, onboarding name/avatar, login banner, alerts and error states |

## Character rules

- Orange feathers with cream face and belly, dark plum feather tips, dark purple over-ear headphones with an orange music note on the earcup.
- Bold dark-purple outline, flat-shaded illustration style.
- Keep proportions and colours consistent; do not stretch or crop the assets.
- Launcher icon: full-bleed deep plum background with a soft centre ring and the flying singing mascot centred inside the adaptive safe zone.

## Font

Fredoka (Medium 500, SemiBold 600, Bold 700) — SIL Open Font License 1.1. Source: https://github.com/google/fonts/tree/main/ofl/fredoka. Licensed under the OFL; the app bundles the static instances as `fredoka_medium.ttf`, `fredoka_semibold.ttf`, and `fredoka_bold.ttf`.

Personalization also offers System Sans, Serif, Monospace, and the bundled BBH Bartle display face. These use platform font families (no extra dependency).

## Rebuilding assets

```bash
python3 branding/tools/build_assets.py
python3 scripts/generate_launcher_icons.py
```

Sources are the three files in `branding/source/`. The build script removes the white background, rebuilds the 512 px transparent mascots, and regenerates the default legacy/adaptive launcher icons and store icon.
