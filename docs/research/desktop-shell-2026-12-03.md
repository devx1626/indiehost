# Desktop-shell research for 0.5.0

> **Status:** Research note and implementation record.
> **Date:** 2026-12-03
> **Scope:** The graphite/amber shell, Home/Library split, Apps overlay and grouped
> Settings shipped in `0.5.0`.
> **Method:** GitHub web, API and raw-file reads only. No repository was cloned into
> IndieHost, and no upstream source file, icon, font, colour value, theme asset or
> translation was copied. The implementation is original Kotlin/Compose.

## Why this note exists

`0.4.1` completed the state and accessibility work but still looked like a game client:
near-black blue, a gradient hero, an all-caps chrome and a modal drawer. The 0.5.0
redesign takes **conventions** from Cinnamon and COSMIC — panel + dock, layered surfaces,
one navigation source, readiness groups, a searchable Apps list and grouped settings —
without taking their bytes. This note records the evidence and the boundary.

## 1. Sources and licences

| Source | Pin | Licence | What was studied | What was not used |
| --- | --- | --- | --- | --- |
| [linuxmint/cinnamon](https://github.com/linuxmint/cinnamon) | `ef3485c7e2116df9735a05f9fe15db9dd4e12497` | GPL-2.0-or-later | Panel/menu information architecture, weighted search, keyboard and screen-reader order, grouped settings, semantic tokens | GJS/Clutter code, SCSS, SVG/PNG icons, `.ui` files, translations, palette values |
| [pop-os/libcosmic](https://github.com/pop-os/libcosmic) | `d008317289d42cd530e989d29657ed4910545bed` | MPL-2.0 | 4dp spacing rhythm, layered surfaces, search focus model, container/component split | Rust/RON source, theme files, icons, fonts, wallpapers, `cosmic-` names |
| [pop-os/cosmic-launcher](https://github.com/pop-os/cosmic-launcher) | `dc4be6132f74bab898e855372243576a270ac80d` | GPL-3.0 | Full-height search overlay, alphabetical list, empty/no-match states | Rust source, icons, theme values, App-ID prefixes |
| [pop-os/cosmic-panel](https://github.com/pop-os/cosmic-panel) | `7e3dc12e50d80181b8f935a33e5896e3a76ec096` | GPL-3.0 | Panel/dock separation, contextual panel content, dock spacing | Rust source, theme values, icons |
| [pop-os/cosmic-settings](https://github.com/pop-os/cosmic-settings) | `ed6764870c640b4753538ede5c9547f8deae24ca` | GPL-3.0 | Grouped settings cards, dependency-gated rows, two-step destructive actions | Rust source, icons, theme values |
| [devx1626/DroidDeck](https://github.com/devx1626/DroidDeck) | `5f08828` | GPL-3.0 | One navigation source, explicit back chain, reserved badge slot, designed empty/loading states | Kotlin/JNI source, artwork, colour logic, icons |

The licence rule from [docs/ui-ux-research.md](../ui-ux-research.md) still applies: a
commit pin and a licence record are required before a pattern is adopted. Copyleft
projects are read for behaviour, never for code or assets.

## 2. Patterns adopted in 0.5.0

### Shell

- A **48dp top panel** carries the brand and the current screen on Home/Library, and a
  back arrow plus title on Settings. The date sits on the right. This is the Cinnamon
  panel convention: context first, global actions last.
- A **floating 56dp dock** with Home, Library, Apps and Settings. The selected destination
  gets a tinted pill and an accent icon; the dock is the only persistent navigation.
- **Apps is an overlay, not a fourth tab.** It hides the dock, has its own header and
  autofocuses search, the way a desktop menu takes over the screen while it is open.
- **Settings stays inside the shell** so the dock remains a real destination. Its back
  arrow returns to the screen it was opened from.
- The backdrop is a static graphite gradient with a faint amber wash. There is no
  wallpaper, blur, spring, screen-transition or continuous animation. The system animator
  scale is surfaced as the read-only reduced-motion row in Settings.

### Screens

- **Home** is a launch surface: one compact Continue card, the recent apps row and a
  three-row Library preview. Tools moved to Settings and Library.
- **Library** adds search, readiness groups (`Ready to play`, `Needs setup`,
  `Unavailable`), full rows and lost-folder recovery. The group is derived from the same
  `LibraryReason` the row badge shows, so the two cannot disagree.
- **Apps** is an alphabetical list. A blank query produces letter sections; an active
  query produces one ranked result list. This follows Cinnamon's weighted search without
  copying its match weights.
- **Settings** is a full-screen grouped screen: Library (folders, rescan, forget,
  Butterscotch, data.win checker, recents), System (home app, usage access, reduced
  motion), Privacy (counts, copy report, clear actions) and About (version, replay setup).
  Destructive rows still ask twice.

### Tokens and components

- Four neutral surfaces (`Base`, `Surface`, `Raised`, `High`) and one hairline replace the
  old blue panel/card/edge triple.
- One amber accent, one on-accent ink and three status tones. Every text/status pair is
  covered by `ContrastTest`.
- 12dp panels, 10dp cards/buttons, 8dp chips, 16dp gutters, 48dp panel, 56dp dock and
  56/64dp list rows.
- Sentence case throughout; no all-caps labels and no wide tracking.
- Original 24dp vector shell icons and an amber brand mark. No icon dependency.

## 3. Patterns deliberately left out

- Cinnamon's two-pane menu sidebar, favourites reordering and applet model: too much
  navigation for a four-destination phone launcher.
- COSMIC's tiling, window rules, desktop contexts and configurable panel applets: no
  window manager exists here.
- DroidDeck's rail/pane focus system, blur and infinite canvas: wrong for a low-end Helio
  A22 and for a Compose-only stack.
- Landscape two-pane, Library filter chips, a grid/list toggle and dock auto-hide: kept
  for 0.5.1 until the phone build has been used.

## 4. Verification boundary

This note records design research, not a device test. The host gate covers tokens,
`ShellState`, library grouping, Apps sections and preview keys. The manual cases
MT-46…MT-54 in [TESTING.md](../../TESTING.md) cover the shell on hardware; they were not
run in this environment because no phone, emulator or `adb` was available.
