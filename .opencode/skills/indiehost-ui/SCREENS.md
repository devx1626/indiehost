# Screen and state reference

This is the screen-by-screen companion to `SKILL.md`. Use it when adding a state or
checking that every condition has a designed surface.

## Home

Order inside `LazyColumn` (`DockContentPadding`):

1. **Continue card** — first launchable item, else first item, else the empty/setup
   state. 64 dp art, amber context label (`Continue playing`, `Get started` or
   `Needs setup`), title, subtitle, one full-width action. No gradient hero, no oversized
   ghost initial.
2. **Recent** (when enabled) — horizontal 72 dp tiles; loading, no-usage-access and
   empty states; privacy caption.
3. **Library header** — count + `View all`.
4. **Library preview** — first three rows; setup/empty `StateCard` when needed.
5. **Scan state** — only when a scan message exists; retry on warn/blocker.
6. **Status** — transient message, if any.

Home must stay usable with zero games and without the home role.

## Library

1. Search field.
2. Lost-folder cards (one per revoked root, reconnect action).
3. Readiness sections:
   - `Ready to play`: `reason == null`.
   - `Needs setup`: pin needed, folder needed, runtime M3, Ren'Py/LOVE/ScummVM,
     duplicate.
   - `Unavailable`: detector blocked, missing.
4. Scan state.
5. `Manage folders` → Settings.

Rows show art, title, one-line reason and either Play or a status badge. Tapping a row
with a `Game` opens the detail dialog; a pin-only row launches.

## Apps

- Full-height overlay; dock hidden.
- Own header: back arrow, `Apps`, app count.
- Search autofocuses once; blank query → A–Z sections; query → ranked flat list.
- Empty/loading/no-match states use `StateCard`.
- Long-press opens the system app-info page.
- Launching an app closes the overlay.

## Settings

Dock stays visible. Top panel: back arrow + `Settings`.

Groups:

- **Library** — folder count/add, per-root access + reconnect, rescan, forget (two-step),
  show recents, Butterscotch + install help, data.win checker.
- **System** — home app, usage access, reduced motion.
- **Privacy** — local counts, copy report, clear recents/covers (two-step).
- **About** — version, about text, replay setup (two-step).

Destructive rows ask twice. Rows whose capability is missing are hidden or disabled, not
silently inert. A local `actionMessage` confirms the last action; transient app-wide
messages use `showStatus`.

## Detail dialog

- Resolves the id against the merged library at the shell level, so Home and Library
  share it.
- Cover (if any), title, engine/WAD/location, cover pick/remove, reason, Play, pin link
  for GameMaker VM, remove (two-step), close.
- Play and remove dismiss the dialog; link/cover actions keep it open.

## Rotation and process death

`ShellState` is saved as screen/apps/detail/settingsReturn names and restored through
`ShellState.restore`; unknown names fall back to defaults. Onboarding step and status
are saved separately. Search text is `rememberSaveable` inside Library/Apps. The data.win
report is `rememberSaveable`; an in-flight check is not preserved.

## Preview keys

`LauncherPreviews.kt` is the single source for device-less states:
`home-empty`, `home-populated`, `library-groups`, `library-no-matches`, `apps-list`,
`apps-no-matches`, `settings`. `LauncherPreviewsTest` asserts all seven keys exist.
Add a state to both the preview list and the test.
