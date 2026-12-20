# Huni Brand Assets

Official visual identity for Huni (v0.9.23 redesign). All assets are individual files; the complete brand sheet is not used in the app.

## Folder layout

| Path | Contents |
| --- | --- |
| `mascot/` | Transparent 512×512 mascot PNGs: `huni-mascot-singing.png`, `huni-mascot-happy.png`, `huni-mascot-curious.png`, `huni-mascot-sleeping.png`, `huni-mascot-surprised.png`, `huni-mascot-concerned.png` |
| `wordmark/` | `huni-wordmark.svg` (the official wordmark used by the app), plus older `huni-wordmark-cream.png` and `huni-wordmark-dark.png` samples |
| `app-icon/` | `huni-app-icon-512.png`, `huni-adaptive-foreground.png` (432×432), `huni-adaptive-background.png` (432×432) |
| `palette/` | `huni-brand-palette.png` colour swatch |
| `icons/` | Music and UI vector icons used by the app (music note, home, search, library, settings, download, queue, favorite, playback controls, shuffle, repeat, mic, equalizer). Styled with the palette at runtime. |
| `tools/build_assets.py` | Reproduces mascot cleanup, legacy wordmark samples, palette swatch, and Android launcher icons |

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

## Mascot expressions

| Expression | Asset | Where it is used |
| --- | --- | --- |
| Singing | `huni_mascot_singing.png` | Active playback (player, Home banner, update dialog, onboarding welcome, loading) |
| Happy | `huni_mascot_happy.png` | Successful interactions, Home idle banner, onboarding finish, Settings |
| Curious | `huni_mascot_curious.png` | Discovery and search, onboarding name step, login banner |
| Sleeping | `huni_mascot_sleeping.png` | Idle, empty lists, paused player |
| Surprised | `huni_mascot_surprised.png` | New discoveries (available for future use) |
| Concerned | `huni_mascot_concerned.png` | Errors, failed loads, media-info failures |

## Character rules

- Orange feathers with cream face and belly, dark plum feather tips, dark purple over-ear headphones with an orange music note on the earcup.
- Bold dark-purple outline, flat-shaded illustration style.
- Keep proportions and colours consistent; do not stretch or crop the assets.

## Font

Fredoka (Medium 500, SemiBold 600, Bold 700) — SIL Open Font License 1.1. Source: https://github.com/google/fonts/tree/main/ofl/fredoka. Licensed under the OFL; the app bundles the static instances as `fredoka_medium.ttf`, `fredoka_semibold.ttf`, and `fredoka_bold.ttf`.

## Rebuilding assets

```bash
# Inputs expected in $HUNI_BRAND_SRC (default /tmp/huni-brand): mascot_<name>.jpg, fonts/Fredoka-Bold.ttf, fonts/Fredoka.ttf
python3 branding/tools/build_assets.py
```

The mascot sources are recreations matching the supplied brand reference (see `docs/redesign-report-v0.9.23.md` for the limitation).
