# Huni v0.9.23 — Meet the new Huni

Huni 0.9.23 is a visual redesign built on the v0.9.22 baseline. It introduces the official Huni bird mascot, a warm charcoal and orange design system, redesigned screens, and a clearer update notification. Playback, library, search, downloads, login, offline use, and existing data stay the same.

## What's new

- **Huni bird mascot** with six expressions used across the app: happy for success, curious for discovery, singing for playback, sleeping for idle and empty states, surprised for new finds, and concerned for errors.
- **New brand assets**: adaptive app icon, monochrome icon, Play Store icon, cream and dark wordmarks, mascot poses, and the official colour palette, all under `branding/`.
- **New default theme**: deep charcoal and near-black backgrounds, warm orange accents, cream text, and restrained purple details. Light, dark, and system themes are supported, and the existing accent palettes remain available.
- **Redesigned update prompt**: shows the new version, installed version, a short title, a summary, key features, important fixes, plus **View changelog**, **Update now**, and **Not now**.
- **Better update notifications**: include a readable summary and a changelog action, never repeat for the same version after dismissal, and wait until playback stops before showing the in-app prompt.

## UI & Design

- Rounded Fredoka headings, labels, and pill buttons; softer cards and list styling.
- Redesigned onboarding and first-run setup with the singing mascot and the Huni wordmark.
- Redesigned Home banner, pill search bar, chips, Settings header, and player mascot.
- Rounded album and playlist artwork; empty states use the sleeping mascot; media-info errors use the concerned mascot.

## Bug fixes

- Player **3-dot menu → Details (More info)** flow hardened on the v0.9.22 baseline: the menu dismisses before the info sheet opens, pending sheet content is serialized, and volume and equalizer actions tolerate player-service races.
- Media info failures show an error state instead of blank content.
- Update notifications do not repeat for a dismissed version.
- Update checks never show an empty prompt: missing GitHub release notes fall back to bundled notes.

## Version

- `versionName`: `0.9.23`
- `versionCode`: `49`

## Notes

- No new dependencies, no Firebase or Google Sign-In, no ads, no mandatory account.
- FOSS, GMS, and Izzy flavors and the `:app` / `:innertube` modules are unchanged.
- Existing signing configuration is untouched.
