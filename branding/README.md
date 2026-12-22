# Huni Brand Assets

Official visual identity for Huni (v0.9.26 asset refresh). The app uses the current vector wordmark and separate transparent mascot/icon artwork; preview sheets are not bundled into the app.

## Folder layout

| Path | Contents |
| --- | --- |
| `source/` | Canonical 1024×1024 transparent source art for seven mascot poses plus `huni-launcher-mark.png` |
| `mascot/` | Rebuilt 512×512 transparent PNGs for the seven expression poses |
| `wordmark/` | `huni-wordmark.svg`, the current official wordmark used by the app; it is unchanged in this refresh |
| `app-icon/` | Deep-plum 512px store icon and 432px adaptive foreground/background outputs |
| `icons/` | Huni-themed vector icon source set |
| `tools/build_assets.py` | Rebuilds expression resources, default launcher icons, monochrome assets, and store artwork from transparent sources |

Android resources live in:

- `app/src/main/res/drawable-nodpi/huni_mascot_*.png` and the Wrapped screen's `app_logo.png`
- `app/src/main/res/drawable/huni_wordmark.xml` (the existing vector drawable; unchanged)
- `app/src/main/res/mipmap-*/ic_launcher*.png` (legacy, round, adaptive foreground/background, and monochrome, mdpi–xxxhdpi)
- `app/src/main/res/mipmap-*/launcher_icon_*` (palette-selectable icon variants)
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

## Mascot poses

| Pose | Asset | Typical app use |
| --- | --- | --- |
| Singing / flying | `huni_mascot_singing.png` | Playback, Home, loading, update and success states |
| Happy | `huni_mascot_happy.png` | Home idle and onboarding |
| Curious | `huni_mascot_curious.png` | Discovery, login and search |
| Sleeping | `huni_mascot_sleeping.png` | Idle, empty lists and paused player |
| Surprised / peeking | `huni_mascot_surprised.png` | Friendly discovery and onboarding moments |
| Concerned | `huni_mascot_concerned.png` | Empathetic error states |
| Thumbs-up | `huni_mascot_thumbs_up.png` | Onboarding completion |

## Character rules

- Cream face and belly, warm orange crest and wings, dark plum feather accents, deep-plum headphones with an orange note.
- Bold dark outline and softly shaded sticker-style illustration.
- Keep character identity and proportions consistent. All poses are standalone transparent art; do not use a combined brand sheet in app surfaces.
- The current wordmark remains as-is. Launcher icons use a separate close-up mascot mark on deep plum; monochrome layers are generated from its alpha silhouette.

## Font

Fredoka (Medium 500, SemiBold 600, Bold 700) — SIL Open Font License 1.1. Source: https://github.com/google/fonts/tree/main/ofl/fredoka. Licensed under the OFL; the app bundles the static instances as `fredoka_medium.ttf`, `fredoka_semibold.ttf`, and `fredoka_bold.ttf`.

Personalization also offers System Sans, Serif, Monospace, and the bundled BBH Bartle display face. These use platform font families (no extra dependency).

## Rebuilding assets

```bash
python3 branding/tools/build_assets.py
python3 scripts/generate_launcher_icons.py
```

The first script reads the seven pose files and `huni-launcher-mark.png` from `branding/source/`, preserves their native transparency, and regenerates app and store icon resources. The second rebuilds the existing palette-selectable icon variants from `scripts/assets/huni_bird_transparent.png`.
