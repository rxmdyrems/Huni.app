# Huni Changelog
> Every notable change to Huni, newest first. New release-text emoji prefixes follow CONTRIBUTING.md.

## v0.9.36 (2026-12-28)
Reader redesign with a new home, browsing pages, reading controls and updated navigation styles.

### ✨ New Features
- ✨ Reader home now has a large Continue reading card with cover, chapter, progress and Resume. The cover grid shows progress badges, one layout toggle replaces Blocks and Big type, and Import files and Sources are compact. The empty state shows Huni with large Import files and Browse sources buttons.
- ✨ Source browsing now has a Source page with logo, tags, search, filter, Popular and Latest rows with See all. Search opens a top field with Back and clear and a 3-column cover grid. Titles open a Details page with a cover that fades into the background, title, genres, Continue or Start, source selector with Wrong title?, My List, Share, Web, Overview and Chapters.
- ✨ The reading screen now uses round Back and menu buttons, a center title and page pill, and a bottom bar with Previous, a page slider and Next. Chapter and settings open in rounded sheets. Tap the page to hide or show the controls, and the last page is remembered.
- ✨ Appearance now offers Dock and Liquid Glass navigation styles with a live preview and Reset. Home, Search, Library, Reader and the menu button stay in the dock.
### 🎨 UI & Design
- 🎨 Reader pages, source pages and sheets use Huni colors, the Fredoka font and the Huni buddy.
- 🎨 Covers load lazily and stay in the image cache. Loading, offline and error states show clear messages and a Retry button where useful.
- 🎨 Reader home leaves room for the mini-player and navigation bar so they never cover the last row.
### 🐛 Bug Fixes
- 🐛 Status bar icons now turn light on dark Reader pages and dark on a white Reader page.
- 🐛 Existing imports and saved reading progress are kept. A chapter that is already in the library opens at its saved page.
- 🐛 Classic navigation values move to Dock, and Reset shows all four tabs again.
### 🛠 Internal Changes
- 🛠 Added the existing Mihon Latest updates call. No new source system or backend was added.
- 🛠 Bumped `versionName` to `0.9.36` and `versionCode` to `62`.

## v0.9.35 (2026-12-28)
Small fixes and improvements.

### ✨ New Features
- ✨ Redesigned Appearance > Theme with System, Light and Dark preview cards, six accent colors (Huni, Clay, Forest, Ocean, Plum and Graphite) in a 3x2 grid, and a live preview with a button, icon and mini-player.
### 🎨 UI & Design
- 🎨 Dark-mode accents are softer versions of each color. Text and controls keep at least 4.5:1 contrast in light and dark.
- 🎨 Removed theme colors map to the closest new color, and the matching launcher icon follows the mapped color.
- 🎨 "Match app icon to color" sits below the color grid with a short warning.
### 🐛 Bug Fixes
- 🐛 The player, Achievement Roadmap, Settings and all other Huni birds now use the selected bird color, hat, glasses and frame. Huni closes its eyes while music plays and opens them when paused.
- 🐛 Huni now shows one chat bubble at a time, above or beside the bird, so bubbles never stack or cover controls.
- 🐛 The About top bar now stays solid over scrolled content.
- 🐛 Status and navigation bar icons now match the screen: dark on light screens and light on dark screens.
- 🐛 Fixed the About avatar check mark contrast in dark mode.
- 🐛 Fixed the Search hint text contrast and mini-player spacing in search results.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.35` and `versionCode` to `61`.

## v0.9.34 (2026-12-25)
### ✨ New Features
- ✨ Added cosmetics in Settings > Cosmetics: 10 hats, 6 pairs of glasses, 6 frames, 5 streak frames and 18 backgrounds, plus your own photo as a custom background kept on device. One shared avatar component draws your bird with its hat, glasses and frame in the Home header, the profile page, onboarding and the shop. Hats and glasses sit only on the bird, and its tuft hides under a hat.
- ✨ Every user gets one free hat, one free frame and one free background. Other items cost 50, 120 or 250 points. Glasses always cost points. A purchase is charged once and owned items stay owned.
- ✨ Streak frames are claim-only. Reach 3, 7, 14, 30 or 100 days, then claim the matching frame with a small confetti popup. Medals you already earned can be claimed too.
- ✨ Added free player chat bubbles to the expanded player. Huni says a short, varied line now and then with a long cooldown. Bubbles have no click area, never touch audio or controls, stop on pause and can be turned off in Settings.
- ✨ Added "View onboarding again" in Settings. The welcome pages now include a "Make it yours" page that introduces cosmetics, streak frames and player bubbles, and you can swipe forwards and backwards. Your name, avatar, points and items stay the same.
### 🎨 UI & Design
- 🎨 The onboarding avatar picker, the profile page and the Home header now use the same Huni avatar. The profile page can show your equipped background behind your card.
### 🐛 Bug Fixes
- 🐛 Fixed the blank gap at the bottom of the account sheet while signed out. The sheet now wraps its content.
- 🐛 Retrying an update after a failed install or a missing permission no longer downloads the APK again when the cached file is still valid. A verified APK is kept until install succeeds or you cancel.
- 🐛 Fixed the avatar art alignment. The bird, glasses, hats and frames now use one shared centre, so hats sit on the head, glasses on the face and frames around the bird in onboarding, pickers, Cosmetics, About and the Home header. Nothing is shifted or clipped.
- 🐛 Removed the light notch at the top of the bird background. A hat now hides only the tuft with the backdrop colour. The gamer headset keeps the tuft visible.
- 🐛 Onboarding now has one Back button at the bottom and keeps Close at the top. The "Make it yours" page uses shorter text and tighter spacing, and the avatar picker scrolls so all choices fit on small screens.
- 🐛 The Cosmetics screen now leaves room for the mini-player, so it no longer covers items or labels. Category tabs wrap instead of being cut off, and the grid scrolls to the last item.
- 🐛 The About top bar now matches the page background, including a chosen background image.
- 🐛 The About preset sheet opens fully, uses an even 4-column grid and marks the selected bird with a ring and check badge.
- 🐛 The Cosmetics header now shows a Claim free item button while any free pick is unused.
### 🎨 UI & Design
- 🎨 Added a one-time free pick popup with confetti. It lists an unused free hat, frame and background with Claim and Later. Claim opens that category in Cosmetics, and a free pick is used only after you choose an item. The popup never shows over onboarding or another dialog.
- 🎨 Each frame now has a soft glow in its main colour. Epic and Mythic frames glow stronger. The glow is still in lists, pulses slowly on the profile, and does not animate when system animations are off.
### 🛠 Internal Changes
- 🛠 Converted the cosmetics SVG art to Android vector drawables with gradients. Replaced unsupported text with a rainbow note tile. Background textures draw as small cached tiles.
- 🛠 Bumped `versionName` to `0.9.34` and `versionCode` to `61` for the fixed debug build. The earlier local 0.9.34 build used code 60.

## v0.9.33 (2026-12-24)
### ✨ New Features
- ✨ Recent rewards on the Achievement Roadmap is now a bottom sheet above the mini player. It starts collapsed with a drag handle, the title and only the latest two rewards. Swipe up or tap the header to see the full history. Swipe down or Back collapses it. With no rewards it shows one short line.
- ✨ Added a "Listen, earn, collect" page after Welcome in onboarding. It shows the real point values and streak rules from the reward code, plus a row of all eight medals. Page dots and Back, Next and Skip controls are updated for the new page.
- ✨ Added interactive mascots. The bird is now built from separate body, eye and beak layers with the same art. It blinks every 3 to 6 seconds, sings and bobs while music plays, sleeps after a while when paused, bounces with a surprised face on tap, pulses like a heartbeat during setup, and shows a still image when system animations are off.
### 🎨 UI & Design
- 🎨 Removed the large banner and the separate Local profile card from Home. A small avatar button in the Home header, at the far right, opens the same profile page.
- 🎨 Home now orders content as: header, category chips, Jump back in, Recently Played, Speed dial, then the rest unchanged. Added more bottom space and a more opaque navigation bar so titles do not show through the Home, Search and Library bar.
- 🎨 Added the "Look and feel" section header to Appearance in Settings, styled like "Player & content". Centered the Huni colour label under its orange circle like the other colour labels.
- 🎨 Simplified the loading screen after onboarding: plain background, centered mascot and one line "Setting things up...".
### 🐛 Bug Fixes
- 🐛 Fixed a race where a brand-new user's first medal could be marked as already seen by the one-time acknowledgment migration. The migration now runs before any new unlock is recorded. Old medals from earlier versions still do not replay.
### 🛠 Internal Changes
- 🛠 Added a debug-only medal preview picker that shows any medal celebration without changing stored rewards, points, streaks or history.
- 🛠 Bumped `versionName` to `0.9.33` and `versionCode` to `59`.

## v0.9.32 (2026-12-23)
### ✨ New Features
- ✨ Rebuilt the Achievement Roadmap as a native vertical winding path for all eight milestones: First Listen and the 3, 7, 14, 30, 60, 100 and 365-day streaks. Medals sit on the left and cards on the right. The roadmap opens near the current or next milestone and shows a complete state when every medal is earned.
- ✨ Milestones now show three clear states: unlocked medals are full colour with an Unlocked pill; the current milestone has an orange ring, a Current pill and progress toward its existing requirement; locked medals are grey with a lock and a Locked pill. Tapping a medal explains its requirement, status, progress, remaining days and bonus points.
- ✨ Recent Rewards now sits inside the roadmap. It shows the latest four entries by default, can be dragged or tapped to expand, and expands to the full local reward history.
- ✨ Added a compact trophy button to the Home top bar. It opens the roadmap and shows an attention dot when a new unlocked achievement is not acknowledged yet. Removed the large Trophies & Rewards card from Home.
- ✨ Added a one-time welcome message for the roadmap on the first launch after the upgrade. Its acknowledgment is stored locally.
- ✨ Replaced the eight old trophies with the new official medal artwork. The original SVG files stay in the project unchanged, and each medal now uses a faithful Android vector drawable with gradients, transparency and locked-state greyscale.
- ✨ A new medal shows a celebration popup with the real medal, name, description and bonus points. Each celebration is acknowledged locally and shows only once.
### 🎨 UI & Design
- 🎨 Restored the v0.9.31 presentation for bottom sheets, bottom menus, the photo picker, the changelog sheet and all dialogs. Real centered dialogs keep at least 24 dp of space on each side.
- 🎨 Rewrote the medal details modal as a centered floating card with a 120 dp medal (greyscale with a lock when locked) and an orange "Done" button.
- 🎨 Added a fixed top bar with a back arrow and the title "Points & Trophies" to the points page, and removed the blank gap above the points card.
### 🐛 Bug Fixes
- 🐛 Fixed a crash when opening song information and other content that contains a list inside a sheet or dialog. The shared modal no longer adds a second vertical scroll around content that already scrolls.
- 🐛 Fixed the day counter showing "1 days"; it now shows "1 day".
- 🐛 Medals already unlocked on v0.9.31 are marked as acknowledged during the update, so they do not replay as new. Points, streaks, medals, history and reward rules are unchanged.
### 🛠 Internal Changes
- 🛠 Added local acknowledgment records for medal celebrations and the one-time roadmap introduction. Existing listening (30 seconds), 20-hour streak, queued-download and deduplication rules are unchanged.
- 🛠 Bumped `versionName` to `0.9.32` and `versionCode` to `58`.

## v0.9.31 (2026-12-24)
### ✨ New Features
- ✨ Added a local Trophies & Rewards system with listening points, completed-download points, local-day streaks, milestone bonuses, categorized history, and duplicate-event protection.
- ✨ Added eight original trophy illustrations for first listen and streak milestones, with an editable SVG collection, preview gallery, and ZIP.
### 🎨 UI & Design
- 🎨 Replaced the duplicate Home greeting card with a clickable Local Profile row and added a live Trophies & Rewards card and dedicated themed screen.
- 🎨 Added additional Home bottom scroll clearance while retaining the existing player-aware insets.
### 🐛 Bug Fixes
- 🐛 Fixed first-time onboarding photo selection when no custom avatar file exists; failed or unsupported selections now show an error while keeping the Android Photo Picker and private avatar storage.
### 🛠 Internal Changes
- 🛠 Rewards persist locally, qualify listening after at least 30 seconds of actual playback, and reward only newly queued downloads that complete successfully.
- 🛠 Bumped `versionName` to `0.9.31` and `versionCode` to `57`.

## v0.9.30 (2026-12-23)
### 🎨 UI & Design
- 🎨 Reworked onboarding, profile presentation, mascots, avatars, loading state, update-notification prompt and launcher art in native Compose and Android vector drawables, following the Full redesign while retaining the existing wordmark and avatar choices.
### 🛠 Internal Changes
- 🛠 Removed the “All set” onboarding step and artificial setup delays; the notification rationale now appears at the first eligible update availability.
- 🛠 Added stable identities to dynamic Home content and moved featured-podcast extraction off the main thread; reduced Daily Discover thumbnail decode size.
- 🛠 Bumped `versionName` to `0.9.30` and `versionCode` to `56`.

## v0.9.29 (2026-12-23)
### 🐛 Bug Fixes
- 🐛 Fixed the in-app update install failing with “Need to declare android.permission.REQUEST_INSTALL_PACKAGES”. Huni now declares the permission it needs to open Android's install screen.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.29` and `versionCode` to `55`.
- 🛠 Removed the install-packages permission from the IzzyOnDroid build, since that build leaves updates to the store.

## v0.9.28 (2026-12-22)
### ✨ New Features
- ✨ Added two bottom navigation styles in Appearance → Layout: Dock (compact floating frosted dock with labels) and Liquid Glass (glass capsule with glossy rim, refraction highlights and a sliding lens). Both keep the current tabs, icons, three-dot menu and mini-player spacing.
- ✨ Added Inter, Manrope and DM Sans fonts with their OFL licence files. Removed Serif, Monospace and BBH Bartle; saved users of those fonts move to Fredoka.
### 🎨 UI & Design
- 🎨 Merged Personalization into Appearance and grouped its options under Theme, Text and Layout. Removed the Personalization row and the Interface heading; old links open Appearance.
- 🎨 Made font rows one line, shortened the font preview, removed extra helper text, and matched weight choices to the four bundled weights of every font.
- 🎨 Removed the Huni wordmark from the post-setup loading screen and centred the mascot, a smaller wave and the status text as one compact group with 16dp spacing.
### 🐛 Bug Fixes
- 🐛 Fixed white status bar icons on light cream screens: all dark-mode fallbacks now match, the player restores the app theme on collapse, and the theme re-applies when returning to the app.
### 🛠 Internal Changes
- 🛠 Ported useful Metrolist upstream fixes on a separate branch (`ref/metrolist-upstream-legacy`): OpenAI GPT-5 request parameters, playlist artist/album sorting, queue start song after filtering, playlist sync label layout, and empty cast queue handling.
- 🛠 Bumped `versionName` to `0.9.28` and `versionCode` to `54`.

## v0.9.27 (2026-12-22)
### ✨ New Features
- ✨ Added in-app updates: Huni checks the latest stable GitHub release at most once a day and from Settings → Updates, shows the version and release notes, and offers Update or Later.
- ✨ Updates download inside Huni with progress, cancel and retry. Huni selects the APK for the installed flavor and ABI, verifies the checksum, package name, signing certificate and higher version code, then opens the Android install confirmation with PackageInstaller.
- ✨ The Updates screen explains how to allow installs from Huni, handles offline, rate-limit, low-storage and failed-install cases, and opens system settings when permission is needed.
- ✨ The IzzyOnDroid build disables self-update and says that the store handles updates.
### 🐛 Bug Fixes
- 🐛 Fixed crash reports that started mid-word and lost the exception. Reports now keep the exception type, message, top frames and every `Caused by:` block, and trim only from the middle.
- 🐛 Crash reports now include the thread, time, device, flavor and R8 map ID. The full redacted report is saved in app storage, with Copy and Share as file; GitHub and email bodies stay within their limits, and sharing stays user-initiated.
- 🐛 Fixed the player three-dot menu crash caused by the hidden Add to playlist dialog creating its ViewModel while the bottom sheet was still starting.
- 🐛 Update notifications now open Huni instead of a browser.
- 🐛 Fixed the `NoSuchMethodError` crash when opening the player three-dot menu: the app now compiles against the same Compose Material 3 version (1.5.0-beta02) that ships at runtime, and the volume slider and slim player slider use the current `SliderState` API.
### 🛠 Internal Changes
- 🛠 Each release build archives its R8 `mapping.txt` and reports the R8 map ID, so obfuscated crash reports can be retraced.
- 🛠 Bumped `versionName` to `0.9.27` and `versionCode` to `53`.

## v0.9.26 (2026-12-22)
### ✨ New Features
- ✨ Replaced the Huni mascot artwork with seven coordinated transparent poses: singing, happy, curious, sleeping, surprised, concerned, and thumbs-up.
- ✨ Refreshed the launcher mark across default, adaptive, monochrome, Play Store, and all existing palette-selectable icon variants.
### 🎨 UI & Design
- 🎨 Assigned distinct mascot expressions to the existing app states and used the thumbs-up pose on onboarding completion; interactions and app functionality are unchanged.
- 🎨 Preserved the current Huni wordmark and brand palette.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.26` and `versionCode` to `52`.

## v0.9.25 (2026-12-20)
### ✨ New Features
- ✨ Updated the Huni mascot to the supplied flying singer, sleeping, and pointing poses, and reused them across onboarding, Home, the player, Settings, login, loading, empty, and error states.
- ✨ Replaced the launcher icon with the new deep-plum icon and flying mascot, including adaptive foreground/background, monochrome, store, and palette-matched variants.
- ✨ Added Settings → Personalization with font family and text-weight choices, a live preview, Light/Dark/System appearance, and a curated accent-color set.
### 🎨 UI & Design
- 🎨 Reworked onboarding avatar selection: each frame is a centred equal-size circle, the selected avatar gets a stronger Huni-orange ring, and a small orange badge with a white checkmark sits cleanly at the bottom-right without clipping.
- 🎨 Font choices are applied across the app and restored after restart; Fredoka stays the default.
- 🎨 Huni orange stays the default accent; additional accessible accents are available in Personalization.
### 🐛 Bug Fixes
- 🐛 Local search normalization now folds Greek final sigma, strips all combining marks, and keeps Hangul syllables composed.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.25` and `versionCode` to `51`.
- 🛠 Refreshed brand sources and the asset build script under `branding/`.

## v0.9.24 (2026-12-20)
### ✨ New Features
- ✨ Added the official Huni SVG wordmark as a vector drawable and used it in the Home header, Settings header, Wrapped intro, lyrics image card, and the share-image footer.
### 🐛 Bug Fixes
- 🐛 Fixed “This track is unavailable” playback errors by updating the stream resolver to innertubex v0.13.2 and allowing the progressive stream fallback when adaptive streams fail.
- 🐛 Fixed a crash that could happen when opening track details (More info) from the player menu. Track info now opens in the shared bottom-sheet host without dismissing the player sheet.
- 🐛 Media info loading is now cancellation-safe and falls back to a default icon when an icon is missing.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.24` and `versionCode` to `50`.
- 🛠 Updated `innertubex` from `v0.11.9` to `v0.13.2`.

## v0.9.23 (2026-12-18)
### ✨ New Features
- ✨ Added the Huni bird mascot with six expressions (happy, curious, singing, sleeping, surprised, concerned) across onboarding, Home, the player, Settings, login, loading, empty, and error states.
- ✨ Added a branded app icon, adaptive icon, monochrome icon, Play Store icon, wordmark, and the official brand asset kit under `branding/`.
- ✨ Added a redesigned update dialog that shows the new version, installed version, release title, summary, key features, important fixes, "View changelog", "Update now", and "Not now".
- ✨ Update notifications now include a readable summary and a changelog action, and never repeat for the same version after dismissal.
- ✨ Update prompts wait until playback stops instead of interrupting the music you are listening to.
- ✨ Update checks fall back to bundled release notes when GitHub has no release body, so the prompt is never empty.
### 🎨 UI & Design
- 🎨 New default Huni palette: deep charcoal and near-black backgrounds, warm orange accents, cream text, and restrained purple details, with light, dark, and system support.
- 🎨 Added rounded Fredoka headings, buttons, and labels, plus softer card and button shapes.
- 🎨 Redesigned onboarding and first-run setup with the singing mascot, the Huni wordmark, and pill buttons.
- 🎨 Redesigned Home with a mascot banner that reacts to playback, a rounded search bar, restyled chips, and a new Settings header card with the installed version.
- 🎨 Redesigned the expanded player with a contextual singing or sleeping mascot, rounded album artwork on album and playlist pages, and a warmer Settings list style.
- 🎨 Empty states now show the sleeping mascot, and media-info errors show the concerned mascot.
### 🔧 Improvements
- 🔧 Login keeps optional sign-in and offline use while showing a compact mascot banner and rounded channel cards.
- 🔧 Playlist and album artwork now uses rounded corners instead of sharp 3 dp corners.
- 🔧 Mascot banners, cards, pills, and buttons are reusable design-system components for consistent spacing and shapes.
### 🐛 Bug Fixes
- 🐛 Fixed the player Details (More info) flow on the v0.9.22 baseline: the player menu now dismisses before the info sheet opens, pending sheet content is serialized, and volume and equalizer actions are guarded against player-service races.
- 🐛 Media info failures now show an error state with the concerned mascot instead of a blank or misleading panel.
- 🐛 Update notifications no longer repeat for a version the user already dismissed.
- 🐛 Version comparison and APK install behavior stay on the existing GitHub Releases updater path.
### ⚡ Performance
- ⚡ The redesign adds no new background work or playback changes; mascot art is static pre-rendered PNGs and the theme tokens replace per-screen color literals.
### 🛠 Internal Changes
- 🛠 Bumped `versionName` to `0.9.23` and `versionCode` to `49`.
- 🛠 Added brand sources and a reproducible asset script in `branding/`, with Fredoka (SIL OFL 1.1) fonts.
- 🛠 Added `ReleaseNotes` for parsing GitHub release markdown and bundling fallback notes, plus unit tests.
- 🛠 Synced the automated Spotify GraphQL hash updates from `main` onto the v0.9.22 baseline.
- 🛠 Kept FOSS, GMS, and Izzy flavors, the `:app` and `:innertube` modules, WebView login, and existing data and preferences.

## v0.9.22 (2026-11-20)
### 🐛 Fixes
- 🐛 Delayed notification permission until onboarding completes and added a bounded first-run setup transition.
- 🐛 Replaced the synchronous startup preference read with a bounded asynchronous load so activity recreation cannot block first paint.
- 🐛 Serialized the player menu-to-More info sheet handoff to prevent two modal sheets from opening at once.
- 🐛 Prevented More info from reading player state while the expanded player sheet is still active.
- 🐛 Added direct access to every stored reader chapter from each story card and aligned Blocks cards to equal row heights.
- 🐛 Removed the duplicate Reader header and the bird logo from the setup loader.
- 🐛 Improved onboarding insets, greeting/avatar feedback, light-theme defaults, extension diagnostics, and CI submodule checkout.
### 🎨 UI
- 🎨 Refined welcome spacing and avatar selection feedback while keeping greetings aligned with the current time.
- 🎨 Made bottom-navigation drag magnification continuous instead of snapping between tabs.
### 📚 Reader
- 📚 Added cover-led story cards, selectable Blocks/Big type layouts, one-tap resume, automatic/manual next chapter, and offline chapter downloads.

## v0.9.21 (2026-11-18)
### 🔐 Release
- 🔐 Published production-signed FOSS, Google Cast, and Izzy APKs with the stable package ID so existing users can receive the update.
- 🔐 Verified the production signing certificate and release APK identity in CI.

## v0.9.20 (2026-11-18)
---
### 🎨 UI
- 🎨 Restored the floating liquid-glass navigation treatment with theme-aware tint, accent-aware selection motion, drag interaction, and scroll-responsive compact mode.
- 🎨 Added Appearance controls for glass navigation, collapse-on-scroll, keeping the dock expanded, fluid tab interaction, slim sizing, and visible tabs.
### 🐛 Fixes
- 🐛 Hardened Appearance slider previews and custom player-slider drawing against invalid ranges and non-finite values.
- 🐛 Updated InnerTubeX to v0.11.9 to improve stream-client fallback and playback reliability.

## v0.9.18 (2026-11-16)
### 🐛 Fixes
- 🐛 Preserved the Kotlin, serialization, Mihon source API, OkHttp/Okio, Jsoup, Injekt, and Zstandard runtime classes required by dynamically loaded Mihon extensions in minified release builds.
- 🐛 Added release DEX ABI checks for extension-only runtime classes and exposed the missing class name when dynamic extension loading fails.
- 🐛 Added regression coverage for JSON and compressed protobuf extension catalogs.
---
## v0.9.17 (2026-11-16)
### 🐛 Fixes
- 🐛 Fixed release-build extension loading by preserving the Mihon HttpSource lazy delegate against R8 optimization.
---
## v0.9.16 (2026-11-16)
### 🎨 UI
- 🎨 Refined the floating navigation into a brighter glass pill with swipe magnification, and animated the Menu button into a close icon while the modal is open.
- 🎨 Added a glass-navigation preference in Appearance and fixed Home navigation after changing themes.
### 📚 Reader
- 📚 Added compressed `.pb` extension-index support, language filtering, catalog artwork, and top-positioned editable repository links.
- 📚 Added story-type filtering for extension sources.
### 🐛 Fixes
- 🐛 Fixed extension APK loading by ensuring downloaded packages are not writable when loaded as DEX.
---
## v0.9.15 (2026-11-16)
### 🐛 Fixes
- 🐛 Restored a discoverable Settings entry for update checks and compare GitHub releases by versionCode.
- 🐛 Added scheduled background release checks with network constraints and permission-aware update notifications.
- 🐛 Consolidated About photo controls into one action sheet for gallery, presets, and removal.
- 🐛 Fixed extension-install failure handling so loader and save errors are reported accurately and downloaded APKs are retained for retry.
---
## v0.9.14 (2026-11-15)
### ✨ New
- ✨ Added persistent local profile avatars with custom-photo selection and preset fallback across onboarding, Home, and About.
- ✨ Added MihonKit-powered extension browsing, editable repositories, and source chapter navigation into the reader.
### 🔧 Under the hood
- 🔧 Isolated MihonKit's bundled QuickJS native libraries to avoid runtime library collisions.
### 🐛 Known issues
- 🐛 Extension installation may show “Extension incompatible”; a compatibility fix is planned for a later update.
---
## v0.9.13 (2026-11-14)
### ✨ New
- ✨ Added first-run setup for local profile customization and configurable navigation, plus local audio-file deletion with Android consent.
### 🎨 UI
- 🎨 Replaced the welcome-page placeholder with the transparent Huni glass logo.
- 🎨 Refined the About layout and compact density options.
### 🐛 Fixes
- 🐛 Fixed onboarding startup and data reset so the welcome flow opens at page one.
- 🐛 Fixed secondary-screen routing, duplicate Home greeting, Speed dial alignment, and player-sheet placement when navigation is hidden.
- 🐛 Set new-user navigation to hide Reader and density to 85% while preserving saved preferences.
### 🔄 Updates
- 🔄 Persisted the selected YouTube channel across restarts and kept local profile data excluded from Android backup.
---
## v0.9.12 (2026-11-13)
### ✨ New
- ✨ Added Mihon-inspired right-to-left, left-to-right, vertical, and continuous long-strip reading modes.
- ✨ Added tap navigation, page seeking, and saved reading progress.
- ✨ Added reader options for image scaling, page background, fullscreen, and keeping the screen awake.
---
## v0.9.11 (2026-11-13)
### ✨ New
- ✨ Added a local manga reader.
### 🔧 Under the hood
- 🔧 Fixed the CI debug build keystore.
- 🔧 Kept release APKs on Huni's stable package ID.
- 🔧 Added release APK identity verification and SHA-256 checksums.
---
## v0.9.10 (2026-11-12)

### 🛠️ Fixed
- Local audio files (MP3, FLAC, OGG, WAV, AAC and others) play again.
- Playback error report shows the correct time and no YouTube details for local files.

---

## v0.9.9 (2026-11-11)

### 🔄 Changed
- Fixed the shared switch's doubled off-state outline, leaving one 2dp track on card and surface backgrounds.
- Framed Login with the shared top bar, themed WebView background, loading progress, dark-mode support, and an offline Retry state; added the optional sign-in note to token login.
- Updated palette-matched launcher icons to use contrast-safe palette-colored backgrounds behind the original untinted Huni bird, retaining its monochrome layer.

---

## v0.9.8 (2026-11-11)

### ✨ Added
- Added an optional launcher icon that matches the selected color palette, with adaptive and monochrome variants.

---

## v0.9.7 (2026-11-10)

### ✨ Added
- Added the local crash-report flow with a redacted preview and user-controlled GitHub, email, copy, or dismiss actions.
- Added an offline in-app Changelog screen backed by this file.
- Added a Report a bug link that opens the Huni issue chooser.

### 🔄 Changed
- Unified section headers and responsive screen titles; settings-row titles now wrap within two lines.
- Improved Home card alignment, subtitles, speed-dial labels, and mini-player progress/fade treatment.
- Refined the About layout, Privacy crash-report controls and switch contrast, Android Auto rows, and Appearance settings.
- Documented the shared screen header and title conventions for new screens.

---

## v0.9.6 (2026-11-10)

- Fixed a crash caused by switching launcher aliases from the Dynamic icon colors setting.
- Configured themed monochrome icon resources for Android 13 and newer.
- Removed the misleading in-app toggle; themed icons are controlled by the Android launcher.

---

## v0.9.5 (2026-11-10)

- Replaced the launcher artwork with a transparent glass Huni icon.
- Added adaptive monochrome icon support so Android can apply dynamic theme colors.

---

## v0.9.4 (2026-11-10)

- Added color themes and appearance modes.
- Refined the About screen and Huni release identity.

---

## v0.9.3 (2026-11-10)

- Completed the Huni redesign across Home, Search, mini-player, navigation, Account, and Stats.
- Added the Huni header, wordmark, and bundled title font.
- Refined About links, updater behavior, avatar treatment, and color themes.
- Kept playback and service behavior unchanged.

---

## v0.9.2 (2026-11-10)

- Applied Huni branding, the dark-green palette, and shared rounded Compose tokens.
- Refined the header, filter chips, artwork tiles, settings groups, and bottom navigation.
- Redesigned About with Huni identity, version information, and the displayed developer profile.
- Added the Huni avatar, changelog link, release feed, and update target.

---

<sub>🤍 Maintained by Remy Camiguel · @rxmdyrems · Free and open source (GPL v3)</sub>
