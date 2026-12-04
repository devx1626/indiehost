# IndieHost Specification

> **Status:** Living document · **Version:** 1.0 · **Last updated:** 2026-12-01
> **Applies to:** `0.5.0` (versionCode 7)
> **Related:** [README](README.md) · [MILESTONE-0](MILESTONE-0.md) · [ARCHITECTURE](ARCHITECTURE.md) · [ROADMAP](ROADMAP.md) · [TESTING](TESTING.md) · [LICENSING](LICENSING.md) · [SECURITY](SECURITY.md)

This document is normative. If the code and this document disagree, the code is wrong
unless both are updated in the same change. Requirements carry stable IDs (`FR-`, `NFR-`,
`CON-`) so the roadmap, tests and ADRs can refer to them.

---

## 1. Purpose

IndieHost is an Android home-screen launcher that runs indie PC games natively by
re-hosting their engine. It does not emulate Windows, translate x86, or bundle a
proprietary runner. It fingerprints a game folder, chooses a runtime per engine, and
starts the game.

The launcher is also the product surface: a fast, quiet desktop-style shell with Home,
Library, an alphabetical Apps overlay and Settings, in graphite with one amber accent.
It is deliberately closer to Cinnamon/COSMIC than to a stock phone launcher, but every
token, icon and line of code is original.

### 1.1 Product principles

1. **Native, not emulated.** Only engines with portable bytecode or an HTML5/script
   runtime are supported. No Wine, no x86 translation, no Windows container.
2. **Launcher first.** IndieHost must be a usable daily home screen even with zero games
   installed, no usage access, and no runtime app.
3. **The user supplies the games.** Game data is copyrighted, stays on the device, and is
   never committed, packaged, uploaded or backed up by IndieHost.
4. **Licence isolation.** AGPL runtimes such as Butterscotch run as separate apps. IndieHost
   never forks, links or repackages them.
5. **Weak hardware is the target.** The baseline is a MediaTek Helio A22 (4× Cortex-A53,
   PowerVR GE8300). A feature that only works on a flagship is not done.
6. **Measure, then claim.** Performance and compatibility statements must be backed by a
   device test recorded in the compatibility matrix. Milestone 0's frame rate is not yet
   measured.

---

## 2. Scope

### 2.1 Current release — `0.5.0`

Shipped and expected to work:

- Home-app role with a Compose shell: contextual top panel, floating dock, static
  graphite/amber backdrop.
- Home as a launch surface (compact Continue card, recents, library preview) and a
  full Library with search and readiness groups.
- Persistent library combining pinned `game-` shortcuts and SAF-scanned folders.
- One-tap GameMaker launch through `LauncherApps.startShortcut` via an explicitly linked pin.
- Offline RPG Maker MV/MZ launch in an in-app WebView (device-unverified in this build).
- Recents from usage access when granted, plus locally remembered launches.
- Alphabetical Apps overlay with accent-folding search and long-press app info.
- Grouped Settings inside the shell: folders, Butterscotch, data.win checker, home role,
  usage access, privacy report and destructive-action confirmations.
- User-picked cover art, downsampled to 512 px.
- Pin-request acceptance so Butterscotch games can be pinned to IndieHost.

### 2.2 Planned releases

| Release | Theme | Requirements |
| --- | --- | --- |
| M1 | Real library | FR-17, FR-18, FR-19, FR-20 |
| M2 | RPG Maker MV/MZ WebView runtime | FR-21, FR-22, FR-23 |
| M3 | Ren'Py, LOVE and ScummVM | FR-24 |
| M4 | Compatibility matrix and performance | FR-25 |

See [ROADMAP.md](ROADMAP.md) for exit criteria.

### 2.3 Non-goals

- Unity, Godot and Unreal. They ship per-platform native binaries; there is nothing
  portable to re-host.
- Wine, Box86/Box64, x86 translation, Windows emulation.
- YYC and GMRT GameMaker builds. They contain native code and no `CODE` chunk.
- Distributing, downloading or sourcing game data.
- A store, accounts, cloud saves, telemetry or any network service.
- A general-purpose Android launcher replacement for power users (widgets, icon packs,
  gesture configuration). The home screen is deliberately opinionated.

---

## 3. Supported engines

| Engine | Detection signature | Runtime | Hard constraint | Status |
| --- | --- | --- | --- | --- |
| GameMaker VM | `data.win`, `game.droid` or `game.unx` with `FORM`/`GEN8`, a `CODE` chunk, WAD 8–17 | Butterscotch, installed separately; launched through its pinned shortcut | VM builds only. No YYC/GMRT. WAD outside 8–17 is rejected. | **Implemented** |
| RPG Maker MV | `index.html` plus `js/rpg_core.js`, in the folder root or `www/` | IndieHost-hosted WebView | Offline only; no remote content | Planned (M2) |
| RPG Maker MZ | `index.html` plus `js/rmmz_core.js`, in the root or `www/` | IndieHost-hosted WebView | Offline only; no remote content | Planned (M2) |
| Ren'Py | `game/*.rpy` or `game/*.rpyc`, or a `renpy/` directory | Official Android runtime (RAPT) | Runtime model unresolved: RAPT produces a per-game APK, not a shared runtime | Detection only |
| LOVE | Any `*.love` package in the folder | Official Android build | Runtime model unresolved: the official build is per-game | Detection only |
| ScummVM | A `*.scummvm` marker within two directory levels | ScummVM Android app | Launch route to be researched | Detection only |

### 3.1 Why GameMaker first

GameMaker VM builds are the only case where a permissively licensed, from-scratch runner
(Butterscotch, AGPL-3.0) already exists, targets Android, and supports the exact bytecode
range of the reference game (Undertale 1.08, WAD 16). It is also the riskiest case for CPU
performance, so proving it first de-risks the whole thesis.

### 3.2 Runtime model caveat for Ren'Py and LOVE

RAPT and the official LOVE Android build package a game into an APK; they are build tools,
not a generic installed runtime that accepts a folder. M3 must decide, per engine, between:

- detecting an already-installed per-game APK and launching it, or
- orchestrating a build/install flow (likely out of scope on a phone), or
- marking the engine "detected but not hostable" with an explicit reason.

The decision must be recorded in an ADR before implementation. The same applies to
ScummVM, whose Android app may or may not expose a public launch intent.

---

## 4. Functional requirements

Status values: **Implemented**, **Partial**, **Planned**, **Not started**.

### 4.1 Home and library

| ID | Requirement | Status | Where |
| --- | --- | --- | --- |
| FR-01 | IndieHost declares `CATEGORY_HOME` and can be selected as the device home app. Pressing Home returns to it without reloading. | Implemented | `AndroidManifest.xml`, `MainActivity` |
| FR-02 | When IndieHost is the home app, it lists Butterscotch's pinned shortcuts whose id starts with `game-`, sorted by title, and draws their icons. | Implemented | `ButterscotchShortcuts`, `HomeScreen` |
| FR-03 | Tapping a library tile starts the pinned game through `LauncherApps.startShortcut`; the game runs in Butterscotch's own process. | Implemented | `GameMakerRuntimeAdapter.launchShortcut` |
| FR-04 | When IndieHost is not the home app, the library shows a setup panel and a button that opens the home-app settings. | Implemented | `HomeScreen`, `MainActivity.openHomeSettings` |
| FR-05 | With no pinned games, the library shows a short explanation of Butterscotch's "Add Shortcut to Home Screen" flow. | Implemented | `HomeScreen` |
| FR-06 | The home screen refreshes the game list on every resume, so pins made in Butterscotch appear without a restart. | Implemented | `MainActivity.onResume` |
| FR-26 | The launcher presents Home, Library, Apps and Settings through one shell: a 48 dp contextual top panel and a floating 56 dp dock. Apps is a full-height overlay with its own header and no dock. Settings keeps the dock and returns to the screen it was opened from. | Implemented | `Shell.kt`, `ShellState.kt`, `MainActivity` |

### 4.2 Recents

| ID | Requirement | Status | Where |
| --- | --- | --- | --- |
| FR-07 | Without usage access, recents shows apps launched from IndieHost, most recent first, capped at 8. | Implemented | `Recents` |
| FR-08 | With usage access granted, recents merges the system's foreground events from the last 3 days with locally remembered launches. | Implemented | `Recents.pick` |
| FR-09 | The home screen explains the usage-access trade-off and links to the system setting. | Implemented | `HomeScreen` |

### 4.3 Apps overlay

| ID | Requirement | Status | Where |
| --- | --- | --- | --- |
| FR-10 | Apps lists every launchable activity from `LauncherApps`, one entry per package, excluding IndieHost itself, as an alphabetical list rather than an icon grid. | Implemented | `InstalledApps.load`, `AppsScreen`, `AppSections` |
| FR-11 | Apps search is case- and accent-insensitive over label and package name. An empty query shows A–Z sections; a query shows one ranked result list. | Implemented | `AppSearch`, `AppSections` |
| FR-12 | Tapping a row starts the app through `LauncherApps.startMainActivity`; long-pressing opens its system app-info page. | Implemented | `InstalledApps.launch`, `MainActivity.openAppInfo` |
| FR-13 | Back closes the detail dialog, then Apps, then Settings/Library to their return screen, then Home; on Home it does nothing. The Home key resets to Home and closes every layer. | Implemented | `ShellState`, `BackHandler` |

### 4.4 Tools

| ID | Requirement | Status | Where |
| --- | --- | --- | --- |
| FR-14 | The data.win checker in Settings → Library lets the user pick a file, copies it to the cache on a worker thread, and reports engine, runnable status, WAD version and blocker. | Implemented | `DataWinChecker`, `EngineDetector` |
| FR-15 | The Butterscotch row in Settings → Library opens the runner app, or explains how to install it when missing. | Implemented | `GameMakerRuntimeAdapter.launch` |
| FR-16 | IndieHost accepts `CONFIRM_PIN_SHORTCUT` requests from Butterscotch for `game-` shortcuts so a pin made while it is the home app is recorded against it. The request must still be valid; disabled or unpinned shortcuts are not shown. Other pin requests are declined. | Implemented | `PinPolicy`, `PinShortcutActivity`, `ButterscotchShortcuts` |

### 4.5 Milestone 1 — real library

| ID | Requirement | Status |
| --- | --- | --- |
| FR-17 | Games are persisted across process death and launcher updates using Room, not an in-memory map. A full uninstall is restored by re-scanning the same folder; metadata is app-private and is not backed up. | Implemented (M1) |
| FR-18 | The user can point IndieHost at a games folder (SAF tree) and scan it for supported engines. The read grant is persisted, the walk covers two levels, and a re-scan upserts by stable id without deleting rows or reporting skipped folders. A revoked grant is named per folder with a reconnect action that replaces that tree and rescans. | Implemented (M1) |
| FR-19 | Each game has user-visible title, engine, WAD version (when applicable) and optional user-picked cover art, downsampled to at most 512 px and stored app-private. | Implemented (M1) |
| FR-20 | No hosted engine in M1. In M2 the RPG Maker runtime is code-complete but device-unverified; WebView DOM/localStorage stays app-private and save export is deferred until the runtime is proven on a phone. Butterscotch-owned saves remain Butterscotch's responsibility. | Deferred beyond M2 (scope change recorded in the M2 design) |

M1 implementation notes: `RoomGameRepository` is the persistence seam; `GameScanner`
imports through the pure `GameFolder` seam with run ids, progress and cancellation; a row
not seen by the latest scan of its tree is marked unavailable but never deleted, and
possible duplicates are flagged rather than removed; `LibraryItem` merges scans and pins
with an explicit link and never matches by title. `FolderRoots` derives a label from the
tree URI so a revoked grant can be reconnected per root without exposing the path. Code is
verified by host tests and a debug build,
but the manual M1 cases (SAF grants, covers, reinstall) have not run on a device; see
[TESTING.md](TESTING.md) §3.

### 4.6 Milestone 2 — RPG Maker WebView

| ID | Requirement | Status |
| --- | --- | --- |
| FR-21 | An MV/MZ folder detected by `EngineDetector` can be launched inside IndieHost in a WebView, fully offline. | Implemented (M2, device-unverified) |
| FR-22 | The WebView blocks remote content by default; a game that requires a network request fails visibly rather than silently reaching the internet. | Implemented (M2, device-unverified) |
| FR-23 | Back, pause/resume and audio focus behave like a game, not like a browser page. | Implemented (M2, device-unverified) |

M2 implementation notes: `RuntimeRegistry` selects `GameMakerRuntimeAdapter` or
`RpgMakerRuntimeAdapter`; `GameWebViewActivity` serves SAF documents through
`WebViewAssetLoader` on `appassets.androidplatform.net` with a port derived from the game id
so games cannot read each other's DOM storage, with no `INTERNET` permission and no copy.
SVG is served as octet-stream until a sanitising policy exists. Off-origin requests are
blocked with a visible message, Back asks for
confirmation, and `configChanges` avoids a rotation restart. Loading is **not** verified on
a phone, and encrypted `.rpgmvp`/`.rpgmvo` assets are not decrypted; see
[ADR-0007](docs/adr/0007-webview-offline-assets.md) and [TESTING.md](TESTING.md) §2.1.
`tools/device_checks.sh` provides the workstation commands and a synthetic MV fixture.

### 4.7 Milestone 3 — remaining engines

| ID | Requirement | Status |
| --- | --- | --- |
| FR-24 | Ren'Py, LOVE and ScummVM folders are either launched by a documented route or marked "detected, not hostable" with a reason shown in the UI. No engine may be silently ignored. | Implemented (M3, no runtime added) |

M3 implementation notes: each engine has its own reason — Ren'Py per-game APK (ADR-0008),
LÖVE handoff candidate (ADR-0009), ScummVM configured target (ADR-0010). No adapter was
added for an unresolved runtime model; the library shows `Not hosted` and Launch disabled.

### 4.8 Milestone 4 — compatibility

| ID | Requirement | Status |
| --- | --- | --- |
| FR-25 | A compatibility matrix records device, Android version, RAM, engine, game, WAD, measured fps, audio quality and notes. | Partial (M4): [COMPATIBILITY.md](COMPATIBILITY.md) template exists; no measurements recorded |

---

## 5. Non-functional requirements

| ID | Requirement | Status / target |
| --- | --- | --- |
| NFR-01 | **Cold start** to first frame on the Helio A22 baseline: ≤ 2.0 s. | Target, unmeasured |
| NFR-02 | **Warm resume** (Home key while already running): ≤ 300 ms to the home screen. | Target, unmeasured |
| NFR-03 | **Apps readiness** for ~100 apps: ≤ 1.5 s, loaded off the main thread. | Target, unmeasured |
| NFR-04 | **Game performance** bar from Milestone 0: ≥ 30 fps sustained in Undertale's Ruins walk and a battle, with no audio crackle. | Acceptance bar, not yet measured |
| NFR-05 | **No ANR.** No file copy, fingerprinting, package query or usage-log scan on the main thread. | Implemented |
| NFR-06 | **Offline by construction.** No `INTERNET` permission and no network calls in the launcher. | Implemented |
| NFR-07 | **Privacy.** Usage data and game paths stay on the device. No analytics, accounts or telemetry. | Implemented |
| NFR-08 | **Permission resilience.** Revoking usage access, changing the home app, uninstalling Butterscotch or a stale shortcut must produce a clear message, never a crash. | Partial |
| NFR-09 | **API range.** `minSdk 24`, `targetSdk 34`, `compileSdk 34`. Shortcut features degrade cleanly below API 25/26. | Implemented |
| NFR-10 | **Accessibility.** Icons have content descriptions; text contrast is readable; touch targets are at least 48 dp. | Implemented — `ContrastTest` plus Compose minimum touch targets |
| NFR-11 | **Localisation.** User-visible strings live in resources. | Partial — launcher UI is in `strings.xml`; detector notes stay in pure-Kotlin `:detect` |
| NFR-12 | **Testability.** `:detect` is pure JVM and covered by host tests; Android integration is manually tested on device. | Partial — 19 `:detect` tests and 65 `:app` host tests, no instrumented tests |

---

## 6. Hard constraints

These are not trade-offs. A change that violates one is rejected.

| ID | Constraint |
| --- | --- |
| CON-01 | **Never fork, link, bundle or repackage Butterscotch.** IndieHost may start its exported activities and its pinned shortcuts, nothing else. Doing more makes the combined work AGPL-3.0 and breaks the licence story. |
| CON-02 | **Game data never enters the repository, APK, backup or any upload.** This includes `data.win`, `game.droid`, `*.love`, `*.rpy*`, `*.ogg`, save files and cover art extracted from a game. `.gitignore` and `android:allowBackup="false"` enforce the mechanical part; review enforces the rest. |
| CON-03 | **No network permission, no telemetry, no remote config.** A future engine that needs the network requires an explicit spec change and a user-visible consent flow. |
| CON-04 | **No emulation.** No Wine, no x86 translation, no Windows container, no proprietary runner redistribution. |
| CON-05 | **GameMaker support is VM-only.** A build without a `CODE` chunk is reported as blocked, never attempted. |
| CON-06 | **The launcher works with zero games.** A missing runtime, empty library or denied usage access must leave a usable home screen, not a setup wall. |
| CON-07 | **No third-party artwork or trademarks in shipped branding.** The palette is original graphite/amber; desktop-shell conventions were studied from Cinnamon/COSMIC but no upstream code, palette value, icon, font or asset was copied. The public version string is `0.5.0`; the internal identifiers are `IndieTheme`/`Indie` and no third-party product name remains in the build. |

---

## 7. UX specification

### 7.1 Screen map

```
Home ──┬── Continue / library row ──▶ detail ──▶ Play ──▶ Butterscotch / WebView game
       ├── View all / Manage folders ──▶ Library ──▶ Settings → Library
       ├── Apps ──▶ alphabetical overlay ──▶ app
       └── Settings ──▶ Library / System / Privacy / About
```

The shell has three destinations in the dock (Home, Library, Settings) and one overlay
(Apps). The dock is the only persistent navigation.

### 7.2 Shell and Home layout

- **Top panel, 48 dp.** Brand mark + `IndieHost · <screen>` on Home and Library; back
  arrow + `Settings` on Settings. The date sits on the right. One hairline underneath.
- **Dock, 56 dp, floating.** Home, Library, Apps, Settings. The selected destination gets
  a tinted pill and an amber icon; Apps opens the overlay and never shows as selected.
- **Backdrop.** Static built-in graphite gradient with a faint amber wash. No wallpaper,
  no user image, no blur.
- **Home**, top to bottom inside a `LazyColumn` with 16 dp gutters and 88 dp bottom
  padding for the dock:
  1. **Continue card** — compact flat panel, 64 dp art, amber context label
     (`Continue playing`, `Get started` or `Needs setup`), title, one-line subtitle and one
     full-width action. It shows the first launchable item, otherwise the first item,
     otherwise the setup/empty action.
  2. **Recent** — horizontal 72 dp app tiles, or a loading/empty/usage-access state.
  3. **Library header** — count + `View all`.
  4. **Library preview** — first three rows; setup/empty state when needed.
  5. **Scan state** — progress and retry, only while a scan message exists.
  6. **Status** — transient message, only when non-empty.

### 7.3 Home states

| Condition | Continue card | Library |
| --- | --- | --- |
| Not the home app (`canListGames = false`) | "Make it your home screen" + `Choose home app` | Setup card with the same action |
| Home app, no games | "Your library is empty" + `Add folder` | Explanation of the pin/folder flow |
| Home app, games present | First game + `Play` | Three `GameRow`s + `View all` |

### 7.4 Recents states

| Condition | UI |
| --- | --- |
| Apps still loading | Spinner + "Reading your apps…" |
| Usage access denied, no local launches | Explanation + `Allow usage access` |
| Usage access granted, nothing recent | "Nothing opened recently." |
| Any entries | Horizontal tiles, newest first, with the local-only caption |

### 7.5 Library

- Search field first, then lost-folder cards, then readiness groups.
- Groups, in order: `Ready to play` (`reason == null`), `Needs setup` (pin, folder,
  runtime M3, Ren'Py/LOVE/ScummVM, duplicate), `Unavailable` (blocked, missing). The
  group is derived from the same `LibraryReason` the row badge shows.
- Each row: art, title, one-line reason, and either `Play` or a status badge in a fixed
  slot. Tapping a row with a `Game` opens the detail dialog; a pin-only row launches.
- Empty, no-match and scan states use the shared `StateCard`; `Manage folders` opens
  Settings → Library.
- Landscape two-pane, filter chips and a grid/list toggle are deferred to 0.5.1.

### 7.6 Visual language

- Dark-only graphite: base `#0F1113`, surface `#16191C`, raised `#1D2125`, high
  `#252A2F`, hairline `#2C3238`; text `#E7EAED`, secondary `#A8AFB8`, muted `#8E96A0`.
- One amber accent `#F2A65A`, an accent wash `#1FF2A65A`, on-accent `#1A1206`; status
  tones success `#84D6B0`, warning `#E8C468`, error `#EF8F8F`.
- 12 dp panels, 10 dp cards/buttons, 8 dp chips; 16 dp gutters; 48 dp top panel, 56 dp
  dock, 56–64 dp list rows.
- Sentence case; no all-caps labels, wide tracking or negative tracking on small text.
- Original 24 dp vector shell icons and an amber ring/play brand mark. No icon pack,
  third-party artwork, font or asset. No wallpaper or widgets.
- Conventions are taken from desktop shells (Cinnamon/COSMIC); their code, palettes,
  icons and assets are not. See [docs/ui-ux-research.md](docs/ui-ux-research.md).

### 7.7 Apps overlay

- Full-height overlay above the shell; the dock is hidden.
- Own 56 dp header: back arrow, `Apps`, app count.
- Search autofocuses once; blank query → alphabetical letter sections; active query →
  one ranked result list (label prefix, label substring, package substring).
- Rows are 56 dp: 36 dp icon, label, one line. Long-press opens system app info.
- States: loading, no apps, no match with `Clear`.
- Back closes the overlay and returns to the exact screen it was opened from.

### 7.8 Settings

Settings is a full screen inside the shell; the dock stays visible. The top panel's back
arrow returns to `settingsReturn`.

- **Library** — folder count, add folder, per-root access + reconnect, rescan, forget all
  (two-step), show recents, Butterscotch (open or install help), data.win checker.
- **System** — home app, usage access, reduced motion (read-only system state).
- **Privacy** — local counts, copy report, clear recents/covers (two-step).
- **About** — version, about text, replay setup (two-step).
- Rows whose capability is missing are hidden or disabled, never silently inert.
- Destructive actions ask twice. A local message confirms the last action.

### 7.9 Copy rules

- Say what happened and what to do next. No engine jargon in primary UI.
- "Butterscotch is not installed" is followed by the install URL.
- A blocked `data.win` explains YYC/GMRT in one sentence.
- Never blame the user for a system permission they have not granted.
- Sentence case, no exclamation marks, no trailing periods on short labels.

### 7.10 Known UX gaps

- Detector blockers and notes come from the pure-Kotlin `:detect` module and are not localised.
- The date label does not refresh at midnight while the launcher stays in the foreground.
- Landscape two-pane, filter chips, grid/list toggle and dock auto-hide are deferred.

These are tracked in [ROADMAP.md](ROADMAP.md#backlog).

---

## 8. Architecture summary

The full description is in [ARCHITECTURE.md](ARCHITECTURE.md). In short:

| Module | Responsibility |
| --- | --- |
| `:app` | Compose shell, Home/Library/Apps/Settings, detail dialog, SAF scan, covers, offline WebView activity |
| `:library` | `Game` model, `GameRepository` seam and Room persistence |
| `:detect` | Pure Kotlin `GameFolder` seam, engine fingerprinting and GameMaker WAD parsing |
| `:runtimes` | `RuntimeAdapter` contract, adapter registry, GameMaker and RPG Maker adapters |

Dependency direction: `:app` → `:runtimes` → `:library` → `:detect`. `:detect` has no
Android dependencies and is tested on the host.

### 8.1 Key contracts

```kotlin
interface RuntimeAdapter {
    val engine: Engine
    fun canRun(folder: File): Boolean
    fun prepare(folder: File, game: Game): PreparedGame
    fun launch(activity: Activity, game: Game): LaunchOutcome
    fun supportsSaves(): Boolean
}

sealed interface LaunchOutcome {
    data class Launched(val packageName: String) : LaunchOutcome
    data class RuntimeNotInstalled(val packageName: String, val installUrl: String) : LaunchOutcome
    data class Blocked(val reason: String) : LaunchOutcome
}
```

`GameRepository` is the persistence seam; `EngineDetector.Detection` is the detector's
result. `ButterscotchShortcuts` is the only code that talks to the runner's shortcuts.
`RuntimeRegistry.forEngine(Engine)` is the single place that maps an engine to its adapter;
no engine is silently routed to a default.

---

## 9. Data model

| Type | Fields | Persistence |
| --- | --- | --- |
| `Game` | `id`, `title`, `folderPath`, `engine`, `wadVersion?`, `coverPath?`, `addedAt`, `source`, `linkedShortcutId?`, `treeUri?`, `runnable`, `blocker?`, `lastSeenScanId?`, `available` | Room, version 2 schema; app-private |
| `RunnerShortcut` | `id`, `title`, `info` (internal `ShortcutInfo`), `packageName` | Owned by the system/Butterscotch |
| `LauncherApp` | `packageName`, `activityName`, `label`, `icon` | Rebuilt from `LauncherApps` |
| `Detection` | `engine`, `runnable`, `wadVersion?`, `blocker?`, `notes` | Computed, not stored |
| `PreparedGame` | `dataFile?`, `wadVersion?`, `notes` | Computed, not stored |
| `LaunchOutcome` | `Launched`, `RuntimeNotInstalled`, `Blocked` | Transient |

Locally persisted data is the recents list in `SharedPreferences("indiehost.recents")` under
`launches` (capped at 12 package names), SAF tree URIs plus read grants in
`SharedPreferences("indiehost.folders")`, Room rows in `databases/indiehost.db`, and
user-picked covers in `filesDir/covers`. The `data.win` checker copies the chosen file to
`cacheDir/import/data.win` and deletes the directory before each check.
`allowBackup="false"` keeps all of it out of cloud backup.

---

## 10. Permissions and manifest surface

| Item | Why | Notes |
| --- | --- | --- |
| `CATEGORY_HOME` | Be a home app; grants shortcut-host permission | Core product requirement |
| `CATEGORY_LAUNCHER` | Open IndieHost from another launcher | Convenience |
| `CONFIRM_PIN_SHORTCUT` activity | Accept pins from Butterscotch | Exported, translucent, no history |
| `PACKAGE_USAGE_STATS` | Read the system recents log | App-op granted in Settings, optional |
| `<queries>` Butterscotch package | Resolve its launch intent on Android 11+ | Package visibility |
| `<queries>` `MAIN`/`LAUNCHER` intent | Let Apps see installed apps | Standard launcher visibility |
| `allowBackup="false"` | Keep game paths and recents off cloud backup | Hard constraint |

There is no `INTERNET` permission and no runtime permission request.

---

## 11. Performance budgets

All numbers are **targets on the Helio A22 baseline**, not measurements, except the
Milestone 0 game bar. Measure with the protocol in [TESTING.md](TESTING.md).

| Budget | Target |
| --- | --- |
| Cold start to first frame | ≤ 2.0 s |
| Warm resume | ≤ 300 ms |
| Apps list ready (~100 apps) | ≤ 1.5 s |
| Recents refresh | ≤ 500 ms |
| Idle PSS | ≤ 120 MB |
| Main-thread block | < 16 ms per frame; no operation > 200 ms |
| Game | ≥ 30 fps in Ruins walk and battle, audio clean |

---

## 12. Error handling and edge cases

| Condition | Required behaviour | Current |
| --- | --- | --- |
| Butterscotch not installed | Explain and offer the Play Store URL | Implemented |
| IndieHost not the home app | Setup panel + settings button; no crash | Implemented |
| Usage access denied or revoked | Fall back to local launches; explain the setting | Implemented |
| Shortcut launch rejected or stale | Status message telling the user to re-pin | Implemented |
| Pin made while another launcher is active | Explain that pins belong to the accepting launcher and must be re-pinned | Partially documented; no in-app hint |
| Game folder unreadable / file truncated | Detector returns a blocker, never throws | Implemented |
| YYC/GMRT build | Blocked with a one-sentence explanation | Implemented |
| Very large `data.win` | Must not freeze the UI | Implemented — copied and checked on a worker thread |
| App uninstalled between load and tap | Launch returns false and shows a message | Implemented |
| Profile locked / shutting down | `LauncherApps` calls return empty, no crash | Implemented |
| Pin request from a non-Butterscotch app | Reject or ignore, do not record | Implemented — declines shortcuts outside Butterscotch's `game-` namespace |

---

## 13. Acceptance criteria

### 13.1 `0.4.1`

- [ ] All 0.3.0 behaviour below still works after the library/WebView changes.
- [ ] Scanned folders and covers survive process death and launcher updates. — MT-21…MT-27
- [ ] MV/MZ games launch offline without `INTERNET` and no remote request succeeds. — MT-29…MT-31
- [ ] Back/audio/rotation behave like a game; detection-only engines show a reason. — MT-32, MT-34
- [ ] Host gate passes: 19 detector + 3 mapping + 7 runtime + 52 app tests and a debug APK.
- [ ] Installs and launches on API 24 through 34.
- [ ] Can be selected as the home app; Home returns to it with `singleTask` behaviour.
- [ ] Lists pinned `game-` shortcuts only while it is the home app.
- [ ] Tapping a game starts Butterscotch's own activity; no game data is copied.
- [ ] Drawer lists launchable apps, search filters, long-press opens app info.
- [ ] Recents works with and without usage access.
- [ ] `data.win` check reports engine, WAD version, runnable status and blocker.
- [ ] No game data in the APK or repository; `allowBackup="false"`.
- [ ] `./gradlew :detect:test` passes 19/19; `./gradlew :app:assembleDebug` succeeds.

### 13.2 Milestone 1

Implementation is complete; criteria remain open until observed on the baseline device.

- [ ] Room persists games across process death and launcher reinstall. — MT-27
- [ ] A SAF-selected folder can be scanned and imported. — MT-21, MT-22
- [ ] Cover art can be attached and survives restart. — MT-25
- [ ] Not applicable in M1: no hosted engine exists. Butterscotch-owned saves stay in
      Butterscotch and are documented in the UI or help text. — FR-20, MT-24
- [ ] DAO and detector tests pass; manual matrix updated. — detector 19/19, mapping 3/3,
      scanner/merge/cover 16/16; `GameDaoTest` unrun; MT-21…MT-28 unrun

### 13.3 Milestone 2

Implementation is complete; criteria remain open until observed on the baseline device.

- [ ] An MV and an MZ game launch offline in a WebView. — MT-29, MT-33; no device here
- [ ] Back/pause/audio behave; no remote request succeeds. — MT-30…MT-32; no device here
- [ ] The adapter is selected through the same `RuntimeAdapter` seam as GameMaker. —
      registry tests 3/3; adapter selection is host-verified

### 13.4 Milestone 3

- [x] Each remaining engine is explicitly "detected, not hostable" with a reason shown in
      the library.
- [x] The decision is recorded in an ADR (0008, 0009, 0010). No unresolved runtime was
      added.

### 13.5 Milestone 4

- [ ] At least five GameMaker titles are measured on the baseline device with fps, audio
      and notes. — template ready, no device here
- [ ] The matrix is committed (device data only; no game files). — template committed,
      filled matrix blocked

### 13.6 `0.5.0` shell redesign

Host gate is green; device criteria stay open until observed on hardware.

- [x] `ShellState` covers detail → Apps → Settings/Library → Home and Home-key reset;
      `ShellStateTest` passes.
- [x] Home uses a compact Continue card, recents and a three-row library preview; tools
      moved to Settings → Library.
- [x] Library groups rows by `LibraryReason`; `LibraryGroupingTest` passes.
- [x] Apps is an alphabetical list with letter sections and ranked search;
      `AppSectionsTest` passes.
- [x] Settings keeps the dock and groups Library / System / Privacy / About.
- [x] Graphite/amber tokens, original vectors and the amber launcher icon are in place;
      `ContrastTest` passes on every surface.
- [x] Host gate: `:detect:test` 19/19, `:app:testDebugUnitTest` 65/65,
      `:library:test` and `:runtimes:test` green, debug APK builds.
- [ ] Shell, rotation, TalkBack, dock, Apps overlay and Settings verified on the baseline
      device. — MT-46…MT-54; no device here

---

## 14. Open questions

1. **Ren'Py/LOVE runtime model — resolved in ADR-0008/0009.** Both ship per-game builds;
   LÖVE also has a generic player, but its handoff intent is unverified.
2. **ScummVM launch route — resolved in ADR-0010.** A `scummvm:<target>` intent exists, but
   requires a game already configured inside ScummVM.
3. **MV WebView loading — resolved by ADR-0007.** `WebViewAssetLoader` over a SAF tree was
   chosen; copying into app storage is the fallback and a localhost server is rejected.
4. **Offline HTTPS without `INTERNET`.** Confirm on device that WebView calls
   `shouldInterceptRequest` for `appassets.androidplatform.net` with no network permission;
   if it does not, ADR-0007's copy-into-app-storage fallback is required.
5. **Save location and export (FR-20, deferred beyond M2).** WebView DOM storage is
   app-private. Which shared directory is both scoped-storage-safe and survives uninstall?
   `Documents/IndieHost/<game>` vs app-specific external storage. The M2 design defers this
   until the WebView runtime is proven on a device.
6. **Room schema and migration policy.** Version 1 with destructive migration is in place
   while M1 is unreleased; replace it with explicit migrations before release.
7. **Application id.** `com.indiehost.launcher` is explicitly a placeholder. Renaming
   changes shortcut ownership and installed-app identity; do it before a public release.
8. **Launcher licence — resolved.** MIT; see [LICENSE](LICENSE) and [LICENSING.md](LICENSING.md).
9. **Internal branding identifiers — resolved.** `SteamTheme`/`Steam` were renamed to
   `IndieTheme`/`Indie`; the public version string was already clean (CON-07).
10. **Localisation.** Move Compose copy into `strings.xml`; decide whether M1 or backlog.
11. **Work profiles.** `LauncherApps` is queried for `Process.myUserHandle()` only. Support
    for managed profiles is out of scope until requested.

---

## 15. Glossary

| Term | Meaning |
| --- | --- |
| **WAD** | GameMaker's data-file format; the version number is the runtime/bytecode version. Butterscotch supports 8–17. |
| **YYC** | GameMaker's native-compiled output. No `CODE` chunk; cannot run on a bytecode runner. |
| **GMRT** | GameMaker's newest runtime. Native, not supported by Butterscotch. |
| **CODE chunk** | The top-level IFF chunk containing VM bytecode. Its presence distinguishes a VM build. |
| **RAPT** | Ren'Py Android Packaging Tool; builds a per-game Android APK. |
| **Shortcut host** | The current home app's permission to read and start other apps' pinned shortcuts. |
| **Pin** | A shortcut accepted by a launcher via `CONFIRM_PIN_SHORTCUT`. A pin belongs to the accepting launcher. |
| **SAF** | Storage Access Framework; the modern way to let the user choose a folder. |
