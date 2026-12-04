---
name: unslop
description: Finds and removes the visual tells of generated UI, then gives the screen a direction that belongs to the product. Compose/Android adaptation of Damir Sokolovsky's unslop (CC-BY-4.0), tuned for IndieHost's graphite/amber system. Use when a screen looks templated, glowy, over-decorated, unevenly spaced, or when asked to polish or de-slop the launcher UI.
license: CC-BY-4.0. See LICENSE and ATTRIBUTION.md in this folder.
metadata:
  author: adapted for IndieHost from Damir Sokolovsky (@heydamir)
  upstream: https://github.com/heydamir/unslop
  upstream_commit: 620163eedb3529d9cd23a3994ed8d287d06f760d
---

# Unslop for IndieHost

This is a Compose/Android adaptation of **unslop** by Damir Sokolovsky
([@heydamir](https://x.com/heydamir)), licensed CC-BY-4.0. The original method, the
nine-pass order and the direction exercise are his. This version replaces web/CSS
examples with Compose, `dp`/`sp` and IndieHost's own constraints. Keep the attribution
if you copy or adapt this file further.

IndieHost's [AGENTS.md](../../../AGENTS.md), [spec.md](../../../spec.md) and
`IndieTheme.kt` win over anything here. The launcher is dark-only, offline, low-end
phone hardware, and deliberately quiet. Do not import a new icon pack, font, image
asset, animation library or network call to fix a design problem.

## What good looks like

- **One bright element per screen.** Game art and app icons are the colour. The chrome
  stays graphite with one amber accent.
- **Quiet surfaces.** Depth comes from four neutral steps and a hairline, not shadows,
  glows, gradients or blur.
- **A clear idea.** You can say in one sentence what the screen is for and why it
  belongs to a game launcher.
- **Text on calm space.** Short, specific headings; one primary action and at most one
  secondary action.
- **Real material.** Use the real cover, the real app icon, the real status. Do not
  invent a fake chart, badge or stat to fill space.

## Run it

1. **Look at the real screen.** Read the composable, then run or preview it. In this
   repository the host previews live in `app/src/debug/.../LauncherPreviews.kt`; a
   device or emulator is not always available, so say when you could only inspect code.
2. **Audit.** List every tell with its file and line: hue gradients, glows, gradient
   text, emoji labels, all-caps tracked labels, pulsing decoration, uneven spacing,
   mixed corner radii, more than one accent, stock Material purple, generic copy.
3. **Decide the scope.**
   - **Heavy:** many tells across colour, type, spacing and copy. Run all nine passes.
   - **Light:** a designed screen with a few leftovers. Fix only the audit list and keep
     the existing direction.
   - **None:** say so and stop. Never redesign a good screen just to make it different.
4. **Write the direction and stop for confirmation** unless the user already said to
   just do it. Five lines:
   - **Product:** what it does and for whom, in one plain sentence.
   - **Character:** two or three concrete words, not `clean`, `modern` or `premium`.
   - **World:** the material the product belongs to. For IndieHost: a quiet shelf of
     game boxes, graphite metal, one warm lamp.
   - **Moments:** one or two places where the real content gets rich (a cover, a
     screenshot, the Continue card).
   - **Signature:** one small repeated detail only this product would have. IndieHost
     already has the amber ring + play mark; use it sparingly.
5. **Fix in nine passes, in order.** Finish one pass across the screen before starting
   the next. Spacing first, motion last.
6. **Check.** Re-run the previews or the app, compare with the audit, fix what remains.
7. **Report** the direction and one line per pass. Name anything you could not verify.

## 1. Spacing

- Use a 4 dp grid. IndieHost's scale is 4, 8, 12, 16, 24, 32; 56/64 dp for rows and
  48/56 dp for panel/dock heights are intentional exceptions.
- Equal things get equal padding, gaps and heights. All rows in a list share one height.
- Space inside a group is smaller than space between groups.
- Align icons in one column and labels on one baseline. No stray `offset` or one-off
  `padding` to fake alignment.
- Check the dock, top panel and settings rows first; that is where spacing drifts.

## 2. Colour

- Build from one neutral ramp. In this repository use `Indie.Base`, `Surface`, `Raised`,
  `High`, `Hairline`, `Text`, `TextSecondary`, `TextMuted`; do not add a new grey.
- One accent: `Indie.Accent`. It marks the primary action, the selected destination or
  one number that matters. Not every icon, border and heading.
- On-accent ink is `Indie.OnAccent`. Every text/status pair must keep 4.5:1; run
  `ContrastTest`.
- Semantic colour only carries meaning: `Success`, `Warning`, `Error`.
- No hue gradients on surfaces, gradient text, coloured glows or shadows, radial colour
  washes behind content, neon borders or glassmorphism.
- On dark surfaces depth is a surface step plus a hairline, not a drop shadow. The dock
  may keep one soft neutral shadow to read as floating.
- A gradient is allowed only as a small tone shift inside one neutral, or the static
  backdrop already defined in `Shell.kt`.

## 3. Icons

- Use the project's original 24 dp vectors in `res/drawable/ic_*.xml`. Do not add an icon
  dependency, emoji or copied icon.
- One size and stroke per context. Shell icons are 20 dp; row art is 36–64 dp.
- Icons take their text role's colour, usually secondary or muted. They do not get their
  own palette.
- Keep a fixed icon box and gap so labels line up.
- Drop icons that add nothing. A section heading does not need a decorative icon.

## 4. Copy

- Sentence case everywhere. No all-caps labels, no wide tracking, no `PLAY NEXT`.
- Headings say what the screen is or what the product does, in plain words. No
  `Welcome back!` or `Unlock your gaming journey`.
- No exclamation marks. No trailing period on buttons, labels or one-line headings.
- Short labels: `Search`, not `Search anything...`.
- Say what happened and what to do next. Do not blame the user for a permission.
- No hype words: supercharge, seamless, unlock, magic, revolutionise, AI-powered.
- No invented claims or fake counts. Use the real library and the real state.
- Keep the existing string resources; add a new string rather than hardcoding text in a
  composable.

## 5. Type

- Use the existing `MaterialTheme.typography` scale. Do not add a font dependency.
- Two weights are enough: 400/500, with 600 only for a rare heading.
- Hierarchy comes from size and colour, not from weight 800 or letter spacing.
- No italic for emphasis, no negative tracking on small text.
- Numbers use one format across a screen. Dates go through `DateFormat` /
  `SimpleDateFormat` (minSdk 24, no `java.time` desugaring).
- Touch targets: 48 dp minimum; 56–64 dp for list rows.

## 6. Layout

- Keep the shell: 48 dp contextual top panel, floating 56 dp dock, content between.
- Apps is a full-height alphabetical list with its own header, not a grid and not a
  fourth dock tab. It hides the dock.
- Settings stays inside the shell; the dock remains visible and the top panel gets a
  back arrow.
- Home is a launch surface: one compact Continue card, the recents row and a short
  Library preview. Tools live in Settings → Library.
- Do not shrink the app into a narrow centred column, and do not add a second
  navigation source.
- The first screen must read as a whole, with no dead band above the dock.
- Landscape two-pane, filter chips, grid/list toggles and dock auto-hide are deferred
  (0.5.1); do not add them without a request.

## 7. Details

- Nested radii: inner = outer − padding, never below 4 dp. IndieHost uses 12 dp panels,
  10 dp cards/buttons, 8 dp chips.
- Counts and metadata are quiet text or a small chip, not glowing pills.
- Status badges have a fixed slot so a long reason cannot reflow a row.
- Selection is a small surface step plus an accent icon, not a gradient with a glow.
- Focus and pressed states exist and stay inside the palette.
- The brand mark is the amber ring + play triangle; do not add a gradient wordmark or a
  sparkle tile.
- The signature detail appears where it belongs and nowhere else.

## 8. Visuals

- Remove decorative filler: blobs, orbs, floating cubes, glowing grids, holographic
  brains, generic robot art.
- Use the real cover, the real shortcut icon, or a deterministic letter plate. That is
  the visual language.
- Do not generate images for a launcher screen. Game art is the content; a generated
  image would be fake content and may carry a licence problem.
- Empty, loading and error states are designed states, not blank space. Use `StateCard`
  with one next action.

## 9. Motion

- Remove looping animation on things that are not live: pulsing dots, shimmer headings,
  breathing glows, floating elements, parallax.
- Keep motion that explains a change: a short fade between shell screens, a press
  response, a progress spinner while work is real.
- One easing curve and a few durations. Never animate width, height, margins or large
  blurs.
- Respect the system animator scale; `Motion.enabled` already does this.
- At most one entrance on load, and only if it helps orientation.

## Checklist

- [ ] Direction written and every pass follows it
- [ ] Spacing on the 4 dp scale; equal things equal
- [ ] Icons, labels and numbers each sit in one aligned column
- [ ] One neutral ramp, three text roles, one accent, 4.5:1 contrast
- [ ] No hue gradients, gradient text, glows, coloured shadows or colour blobs
- [ ] No emoji in the interface
- [ ] One icon set at one size and stroke; original vectors only
- [ ] Sentence case, no exclamation marks, no greeting headline, no unverified claims
- [ ] Type from the existing scale, weights 400–600, no italic, no negative tracking
- [ ] Nested radii add up; 48 dp minimum touch targets
- [ ] Real cover/icon/state, no filler visual and no invented data
- [ ] No looping or bouncy motion; one easing curve; no animated layout properties
- [ ] Template check: swap the product name for another launcher. If the screen still
      fits, push the direction harder in the copy, the content and the signature detail.
