# Huni v0.9.23 — Implementation and Testing Report

## 1. Git baseline

- Selected baseline tag: `v0.9.22` → commit `60a63cedf70f9886e2a8339370301d1eb72a1340` (verified).
- New working branch: `feat/huni-v0.9.23-brand-redesign`, created from `v0.9.22`.
- Default branch `main` check: `main` is **not** a descendant of `v0.9.22`. It is an older 0.9.19-era line with 37 commits after the tag. Of those, 35 are automated `chore(spotify): update GQL hashes` commits; the remaining two (`e224842`, `ad6a571`) predate and are superseded by v0.9.22. The only verified newer stable content on `main` is the automated `docs/spotify-gql-hashes.json` update (last updated 2026-12-18), which was copied onto this branch. No v0.9.22 work was discarded.
- Existing branches and tags were not modified, deleted, or force-pushed. No merge into `main` and no v0.9.23 release/tag was created.

## 2. Player Details crash fix (on the v0.9.22 line)

v0.9.22 already contained the earlier sheet-serialization commits (`04280bd`, `8e54528`, `d446d2a`, `0022cc0`). Work on this branch keeps that fix intact and adds guards on the v0.9.22 code:

- `PlayerMenu`: volume writes and the system equalizer `audioSessionId` read are now wrapped in `runCatching` with Timber logging, so a player-service race cannot crash the menu.
- `ShowMediaInfo`: media-info failures now render a brand error state with the concerned mascot instead of empty content; the existing `runCatching` guards for `YouTube.getMediaInfo`, database collectors, and player reads remain.
- `BottomSheetMenu` / `BottomSheetPage` serialization (`onHidden` → `showPendingAfterMenuDismissal`, `showAfterMenuDismissal`) is unchanged from v0.9.22, and all Details openings still use `showAfterMenuDismissal`.

Note: earlier work in this chat was based on `main` by mistake (a 0.9.19-era line). That branch was not merged; the implementation now lives on a branch created directly from `v0.9.22`.

## 3. Brand assets

Source images supplied in chat were recreated at high resolution because the `.zip` was not present in the workspace:

- Generated six consistent mascot poses on white, removed the background with a flood-fill script, and saved 512×512 transparent PNGs in `res/drawable-nodpi/huni_mascot_*.png` and `branding/mascot/`.
- Rendered the "Huni" wordmark with the bundled Fredoka Bold font plus a drawn orange music-note accent (`branding/wordmark/`).
- Built legacy and adaptive launcher icons (foreground, background, monochrome) for mdpi–xxxhdpi, plus the 512 px Play Store icon.
- Added the official palette swatch (`branding/palette/`).
- Added `branding/tools/build_assets.py` to reproduce the icons and wordmarks from the sources.
- Added `branding/README.md` with the asset inventory, palette, mascot expression mapping, and font licence (Fredoka, SIL OFL 1.1).

## 4. Design system

- `ui/theme/Theme.kt`: new `HuniBrandColors` and `HuniSpacing` tokens; new default `Huni Orange` palette (charcoal/near-black surfaces, warm orange accent, cream text, purple tertiary); rounded Fredoka typography; softer shapes; light/dark/system support preserved; existing accent palettes kept.
- `ui/theme/Font.kt`: added `huniRounded` (Fredoka Medium/SemiBold/Bold, static instances).
- `ui/component/HuniBrand.kt`: `HuniExpression`, `HuniMascot`, `HuniWordmark`, `HuniCard`, `HuniPrimaryButton`, `HuniSecondaryButton`, `HuniMascotBanner`, `HuniPill`, `HuniErrorState`, `HuniIconBadge`.
- `ui/component/HuniUpdateDialog.kt`: branded update dialog with version chips, title, summary, feature and fix lists, and three actions.
- `ui/component/EmptyPlaceholder.kt`: upgraded to show the sleeping mascot plus the existing icon and text for every empty state caller.
- `ui/component/Material3SettingsGroup.kt` and `ChipsRow.kt`: warm rounded icon badges, rounded chip defaults.

## 5. Screens redesigned

- **Onboarding**: welcome page with singing mascot and wordmark; per-step mascots (curious on name, happy on avatar and finish); pill buttons; finish page mascot.
- **First-run setup / loading**: singing mascot, wordmark, and wavy loader.
- **Login**: mascot banner card preserving optional sign-in and WebView flow; rounded channel picker cards.
- **Home**: mascot banner that switches between idle (happy) and playing (singing); rounded search field in Search; restyled chips; existing sections, menus, and navigation preserved.
- **Player**: contextual mascot in the expanded portrait player (singing while playing, sleeping when paused); existing controls and playback logic unchanged.
- **Album, local playlist, online playlist**: rounded 26 dp artwork, primary-tinted artist links.
- **Settings**: brand header card with wordmark, installed version, and an update pill when an update is available; existing settings items preserved.
- **Empty / error / loading states**: sleeping mascot in `EmptyPlaceholder` (library, playlists, search, downloads lists), concerned mascot in `HuniErrorState` and media info errors.
- Global theme affects all remaining screens consistently (colors, rounded shapes, Fredoka headings).

## 6. Update notification

- `utils/ReleaseNotes.kt`: parses GitHub release markdown into title, summary, highlights, and fixes; falls back to bundled v0.9.23 notes, then to a short generic message. Never returns an empty prompt.
- `utils/Updater.kt`: release descriptions fall back to `ReleaseNotes.fallbackDescription` when GitHub returns an empty body.
- `ui/component/HuniUpdateDialog.kt` + `MainActivity`: dialog shows new version, installed version, title, summary, highlights, fixes, **Update now**, **View changelog**, **Not now**. Dismissal is stored per version in DataStore (existing keys), so the same version is not shown again. The prompt is gated while playback is active and appears after playback stops.
- `utils/UpdateCheckWorker.kt`: notification includes a BigText summary and a changelog action; a SharedPreferences marker ensures the same version is notified only once; existing download URL and APK install path are unchanged.
- `ui/component/ReleaseNotesCard.kt`: Settings card shows the structured summary with the singing mascot.

## 7. Version and changelog

- `app/build.gradle.kts`: `versionName = "0.9.23"`, `versionCode = 49`.
- `CHANGELOG.md` and `app/src/main/assets/CHANGELOG.md`: v0.9.23 entry with New Features, UI & Design, Improvements, Bug Fixes, Performance, Internal Changes; previous entries, including v0.9.22, are preserved.
- `docs/release-notes-v0.9.23.md`: GitHub release notes draft (not published).

## 8. Testing and verification

Environment: Linux VM, JDK 21, Android SDK with compileSdk 37.2 / build-tools, Gradle 9.7.0, MihonKit submodule at `61f6e6534cf40eb5691f3c50fd5d0343b411e76d`. Commands used:

```bash
./gradlew --console=plain --no-daemon --no-configuration-cache --no-parallel --max-workers=1 \
  -Pkotlin.compiler.execution.strategy=in-process :app:compileFossDebugKotlin
# BUILD SUCCESSFUL in 5m 7s (no warnings in changed or new files)

./gradlew --console=plain --no-daemon --no-configuration-cache --no-parallel --max-workers=1 \
  -Pkotlin.compiler.execution.strategy=in-process :app:testFossDebugUnitTest :innertube:test
# BUILD SUCCESSFUL in 6m 12s — 251 tests, 0 failures, 0 errors, 0 skipped
# New ReleaseNotesTest: 4/4 passed (markdown parsing, bundled fallback, generic fallback, fallback description)

./gradlew --console=plain --no-daemon --no-configuration-cache --max-workers=2 --continue \
  -Pkotlin.compiler.execution.strategy=in-process \
  :app:lintFossDebug assembleFossDebug assembleGmsDebug assembleIzzyDebug
# BUILD SUCCESSFUL in 33m 16s — lint report generated, all three debug APKs assembled
```

Results:

| Check | Result |
| --- | --- |
| Kotlin compile (FOSS debug) | Passed |
| Unit tests (`:app:testFossDebugUnitTest`, `:innertube:test`) | Passed: 251 tests, 0 failures/errors |
| New release-notes tests | Passed: 4/4 |
| Android lint (`:app:lintFossDebug`) | Report generated: 184 errors, 594 warnings, 3 hints. The project sets `abortOnError = false`; flagged items are pre-existing codebase findings (for example `ForegroundServiceStartNotAllowedException` checks in `MainActivity` and the permission-guarded notify call in `UpdateCheckWorker`), plus one cosmetic `ComposableNaming` warning for the private helper `updateBullets` in `HuniUpdateDialog`. No lint finding blocks the build. |
| FOSS debug APK | `app/build/outputs/apk/foss/debug/app-foss-debug.apk` (105,621,341 bytes, sha256 `64238991fd2949536345ec1740b58217825218e54a0246a533cf216c3d79ab25`) |
| GMS debug APK | `app/build/outputs/apk/gms/debug/app-gms-debug.apk` (107,698,104 bytes, sha256 `9c835a60021c6e896eefd6267babacf2204f31505c8fb7c6f59a6440b27aaa61`) |
| Izzy debug APK | `app/build/outputs/apk/izzy/debug/app-izzy-debug.apk` (105,621,341 bytes, sha256 `6131a89fbcc6b1726d15976562f0f43b0be37efd063b38ce725c4e33fc0d3357`) |
| APK metadata (all three) | package `com.remycamiguel.huni.debug`, versionName `0.9.23`, versionCode `49`, minSdk 26, targetSdk 36, label `Huni` |
| Packaged branding resources | `huni_mascot_*` drawables, `fredoka_*` fonts, and launcher icons are present in the APK |

Checks not possible in this VM:

- No device or emulator is available (`adb devices` is empty, no USB, no `/dev/kvm`). Onboarding, login, offline mode, navigation, search, playback, queue, downloads, library, playlists, reader, extensions, light/dark/system themes, update detection, and the player 3-dot → Details flow were **not** exercised at runtime.
- Production signing and release builds were not run; only debug APKs exist.
- GitHub release-notes fetching was covered by unit tests and fallback logic, not by a live update published on GitHub.

## 9. Known limitations

- **No device or emulator run.** The build VM has no attached Android device, no USB, and no `/dev/kvm`, so the app could not be launched on a device. UI layout, animations, mascot placement, and the update dialog were verified by compilation and code review only.
- **Brand `.zip` and Tarsi screenshots were not present in the workspace.** Brand assets were recreated from the images shown in chat, matching the mascot style, colours, and wordmark direction, but they are not pixel-identical to the original files. Tarsi was used only as a general design direction (rounded, mascot-led, charcoal and orange); no Tarsi assets or layouts were copied.
- **The crash could not be reproduced on a device.** The fix is based on the v0.9.22 code path and static analysis. If a crash still happens, a logcat from the debug build is needed.
- **GitHub release notes for v0.9.23 do not exist yet** because the release is not published. The update dialog therefore relies on bundled notes for 0.9.23 until release notes are published.
- **Release builds were not produced with production signing.** Only debug APKs are generated; signing credentials were not touched.
