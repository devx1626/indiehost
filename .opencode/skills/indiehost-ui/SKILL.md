---
name: indiehost-ui
description: IndieHost's own Compose design system and shell rules. Use when adding or changing a launcher screen, the dock/top panel, a library row, Settings, Apps search, tokens, icons, strings or previews, so the result matches the graphite/amber system and the spec instead of inventing a new one.
license: Original work, same licence as the repository.
---

# IndieHost UI

IndieHost is a local-only Android home screen for indie games. The UI is a quiet
desktop-style shell, not a storefront: a contextual top panel, a floating dock, a
graphite backdrop and one amber accent. The game covers and app icons carry the colour.

Read [AGENTS.md](../../../AGENTS.md) and [spec.md](../../../spec.md) §7 first. If a
request conflicts with the spec, say so and propose a spec change.

## Source of truth

| Concern | File |
| --- | --- |
| Palette, type, shapes | `app/src/main/kotlin/com/indiehost/launcher/IndieTheme.kt` |
| Shell, backdrop, top panel, dock, date | `app/src/main/kotlin/com/indiehost/launcher/Shell.kt` |
| Navigation/back reducer | `app/src/main/kotlin/com/indiehost/launcher/ShellState.kt` |
| Shared cards, rows, buttons, search | `app/src/main/kotlin/com/indiehost/launcher/Components.kt` |
| Home | `HomeScreen.kt` |
| Library + readiness groups | `LibraryScreen.kt`, `LibraryGrouping.kt` |
| Apps overlay + sections | `AppsScreen.kt`, `AppSections.kt`, `AppSearch.kt` |
| Settings + data.win checker | `SettingsScreen.kt`, `DataWinChecker.kt` |
| Game detail dialog | `GameDetailDialog.kt` |
| Activity wiring and actions | `MainActivity.kt` |
| Strings | `app/src/main/res/values/strings.xml` |
| Previews | `app/src/debug/kotlin/com/indiehost/launcher/LauncherPreviews.kt` |

## Tokens

Do not hardcode colours in a screen. Use `Indie.*`:

| Token | Value | Use |
| --- | --- | --- |
| `Base` | `#0F1113` | window, top panel, backdrop |
| `Surface` | `#16191C` | dock, settings cards, search field |
| `Raised` | `#1D2125` | library rows |
| `High` | `#252A2F` | count chips, pressed/selected rows |
| `Hairline` | `#2C3238` | 1 dp outlines and dividers |
| `Text` | `#E7EAED` | primary ink |
| `TextSecondary` | `#A8AFB8` | supporting copy, unselected dock |
| `TextMuted` | `#8E96A0` | captions, metadata |
| `Accent` | `#F2A65A` | selection, primary action, links |
| `AccentWash` | `#1FF2A65A` | selected dock pill |
| `OnAccent` | `#1A1206` | ink on an amber button |
| `Success` / `Warning` / `Error` | `#84D6B0` / `#E8C468` / `#EF8F8F` | status only |

Shapes: `PanelShape` 12 dp, `CardShape` 10 dp, `ChipShape` 8 dp, `ButtonShape` 10 dp.
Spacing: 4, 8, 12, 16, 24, 32 dp; 16 dp screen gutters. Top panel 48 dp, dock 56 dp,
list rows at least 56–64 dp, touch targets at least 48 dp.

Typography: use `MaterialTheme.typography`. Sentence case, two or three weights,
no all-caps labels, no wide tracking, no negative tracking on small text. Dates use
`android.text.format.DateFormat` + `SimpleDateFormat`; `java.time` is not available on
minSdk 24 without desugaring.

## Shell rules

- Four dock items: **Home**, **Library**, **Apps**, **Settings**. Home, Library and
  Settings are destinations; Apps is an overlay that hides the dock and has its own 56 dp
  header with a back arrow.
- The top panel is contextual. Home/Library show the brand mark + screen name; Settings
  shows a back arrow + `Settings`. The date is on the right.
- Back order: detail dialog → Apps overlay → Settings (to `settingsReturn`) → Library
  (to Home) → system. Home key resets to Home and closes every layer. All of this lives
  in `ShellState`, not in ad-hoc booleans.
- Settings keeps the dock visible. Its back arrow returns to the screen it was opened
  from.
- Home is a launch surface: compact Continue card, recents row, three-row Library
  preview, then status/scan states. Tools (folders, Butterscotch, data.win checker)
  live in Settings → Library.
- Library groups rows as `Ready to play`, `Needs setup`, `Unavailable`. The group is
  derived from the same `LibraryReason` the badge shows. Do not add a second mapping.
- Apps is alphabetical: blank query → letter sections; active query → one ranked list.
  Do not switch it to a grid.

## Components

Reuse these instead of writing a local copy:

- `Panel` — surface card with panel radius and hairline.
- `StateCard` — empty/loading/error/success with one action and `FeedbackUrgency`.
- `AccentButton`, `OutlineButton`, `TextAction`, `PlayButton`.
- `GameRow`, `GameArt`, `StatusBadge`, `LostFolderCard`.
- `SearchField`, `AppIcon`, `SectionHeader`, `Hairline`, `BrandMark`.
- `DockContentPadding` (bottom 88 dp) for any screen inside the shell.

New component rules:

- Original Compose/vector drawing only. No icon dependency, copied icon, font or image.
- One icon set, one size/stroke per context; decorative art gets
  `clearAndSetSemantics {}`.
- A status or action slot has a fixed width so long text cannot reflow a row.
- Every interactive element gets a role and a 48 dp target; every status change that
  matters gets a polite live region.
- Strings go in `strings.xml`; do not hardcode user-visible text.

## Verification

```bash
./gradlew :detect:test
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Host tests cover tokens (`ContrastTest`), the back chain (`ShellStateTest`), library
grouping (`LibraryGroupingTest`), Apps sections (`AppSectionsTest`) and preview keys
(`LauncherPreviewsTest`). A green build is not a device test: say what could not run.

When changing behaviour, update `spec.md` §7, `ARCHITECTURE.md`, `TESTING.md` (add a
manual case if it needs a phone) and the previews. When adding a dependency or asset,
record its licence in `LICENSING.md`.

## Hard stops

- No `INTERNET` permission or network call.
- No game data, covers, screenshots or extracted art in the repo.
- No Butterscotch fork/link/bundle; only launch its exported shortcuts.
- No Wine, x86 translation or emulation; no YYC/GMRT builds.
- Do not change `applicationId`, `versionCode` or signing without instruction.
- Do not add a new engine whose runtime model is unresolved.
- Do not publish, tag or push a release without explicit instruction.
