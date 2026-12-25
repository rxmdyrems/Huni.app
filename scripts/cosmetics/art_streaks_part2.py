"""Source art for streak 100-day Mythic frame and backgrounds (from huni-cosmetics.html)."""

MYTHIC = (
    "Mythic", 100, "streak_100",
    '<defs><linearGradient id="crimson" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFD36B"/><stop offset=".5" stop-color="#F0324B"/><stop offset="1" stop-color="#6A0018"/></linearGradient></defs>'
    '<path d="M16 74L-8.0 44L5.0 61L0.0 61L20 60Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 63L-10.2 33L2.8 50L-2.2 50L20 49Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 52L-12.4 22L0.6 39L-4.4 39L20 38Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 41L-14.6 11L-1.6 28L-6.6 28L20 27Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 30L-16.8 0L-3.8 17L-8.8 17L20 16Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<g transform="matrix(-1 0 0 1 100 0)">'
    '<path d="M16 74L-8.0 44L5.0 61L0.0 61L20 60Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 63L-10.2 33L2.8 50L-2.2 50L20 49Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 52L-12.4 22L0.6 39L-4.4 39L20 38Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 41L-14.6 11L-1.6 28L-6.6 28L20 27Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M16 30L-16.8 0L-3.8 17L-8.8 17L20 16Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '</g>'
    '<circle cx="50.0" cy="50.0" r="45" fill="none" stroke="#241B2F" stroke-width="10"/>'
    '<circle cx="50.0" cy="50.0" r="45" fill="none" stroke="url(#crimson)" stroke-width="7"/>'
    '<circle cx="50.0" cy="50.0" r="41.5" fill="none" stroke="#FFF4E6" stroke-width=".8"/>'
    '<path d="M6 40L-3 50L6 60L10 50Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<g transform="matrix(-1 0 0 1 100 0)"><path d="M6 40L-3 50L6 60L10 50Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/></g>'
    '<path d="M34 10L50 -10L66 10L57 8L50 15L43 8Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M34 10L18 -12L28 0L40 6Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<g transform="matrix(-1 0 0 1 100 0)"><path d="M34 10L18 -12L28 0L40 6Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/></g>'
    '<path d="M43 -6L50 -19L57 -6L50 -10Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M20 17L2 2L22 8Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<g transform="matrix(-1 0 0 1 100 0)"><path d="M20 17L2 2L22 8Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/></g>'
    '<path d="M32 90L50 108L68 90L58 93L50 87L42 93Z" fill="url(#crimson)" stroke="#241B2F" stroke-width="1.2" stroke-linejoin="miter"/>'
    '<path d="M50 88L54.9 95L50 102L45.1 95Z" fill="#3EE6FF" stroke="#241B2F" stroke-width="1"/>'
    '<path d="M50 90.8L47.55 95" fill="none" stroke="#fff" stroke-width="1" stroke-linecap="round" stroke-linejoin="round"/>'
    '<path d="M50 -3.5L54.55 3L50 9.5L45.45 3Z" fill="#3EE6FF" stroke="#241B2F" stroke-width="1"/>'
    '<path d="M50 -.9L47.725 3" fill="none" stroke="#fff" stroke-width="1" stroke-linecap="round" stroke-linejoin="round"/>'
)

# Pattern backgrounds: base color and a tile description. Tiles are drawn at runtime and cached.
# pattern kinds: circle, grid, pinstripes, ripples, scallops, checker, confetti, music, plus, carbon
PATTERN_BACKGROUNDS = {
    "bg_soft_dots": ("Soft dots", "#FFF4E6", "soft_dots"),
    "bg_polka": ("Polka", "#FFF9F1", "polka"),
    "bg_night_dots": ("Night dots", "#241B2F", "night_dots"),
    "bg_grid_paper": ("Grid paper", "#FFF9F1", "grid_paper"),
    "bg_pinstripes": ("Pinstripes", "#FFF4E6", "pinstripes"),
    "bg_ripples": ("Ripples", "#E6F4FC", "ripples"),
    "bg_scallops": ("Scallops", "#FDEBE3", "scallops"),
    "bg_checker": ("Checker", "#FFF4E6", "checker"),
    "bg_confetti": ("Confetti", "#FFF9F1", "confetti"),
    "bg_music": ("Music notes", "#FFF4E6", "music"),
    "bg_tiny_plus": ("Tiny plus", "#EEF7F0", "tiny_plus"),
    "bg_carbon": ("Carbon", "#1A1622", "carbon"),
}
