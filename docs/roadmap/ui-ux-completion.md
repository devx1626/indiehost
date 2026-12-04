# UI/UX completion roadmap

> **Status:** Working roadmap derived from [the full repository survey](../research/repository-survey-2026-11-27.md).
> **Goal:** Finish the launcher's UI/UX and trust model with original, MIT-safe code, then
> stop. Emulation is a separate, gated future phase.

## Where we are now

- M1–M4 implemented: Room library, SAF scan, merge/detail/covers, offline MV/MZ WebView,
  engine statuses, compatibility template.
- P0/P1 of the earlier UI findings implemented: real Apps search, shared state cards,
  semantic tokens, reserved badge slots, detail focus/confirmation, WebView loading/blocked
  overlay, debug-only Compose previews.
- 0.5.0 desktop shell implemented: `ShellState`, contextual top panel, floating dock,
  compact Continue card, Library readiness groups, alphabetical Apps overlay and grouped
  Settings in graphite/amber with original vectors.
- Host gate green: 19 detector + 3 mapping + 7 runtime + 65 app tests; debug APK and a
  signed 0.5.0 release APK built locally (0.4.1 is the latest published build).
- Per-root SAF reconnect: a revoked folder is named on Home and in Settings, with a
  `Reconnect` action that replaces that tree and rescans.
- Device verification still open (MT-01…MT-54 and `GameDaoTest`). No performance claims.

## Definition of UI/UX complete

UI/UX work is complete when:

1. Every interactive surface has an explicit empty, loading, error and success state.
2. Pin requests, SAF grants and launches are validated and fail visibly without crashing.
3. Search is local, ranked, accent-insensitive and has a clear affordance.
4. TalkBack focus order and ≥48 dp targets are verified for Home, Apps, detail, Settings and
   WebView.
5. Motion is gated on system animation scale; no blur/spring on the Helio A22.
6. Preview state coverage is host-tested; PNG rendering is blocked on this host (documented).
7. MT-01…MT-54 and `GameDaoTest` have actually run on the baseline device.
8. `COMPATIBILITY.md` contains no guessed numbers and is checked by a host test.
9. Docs, spec, architecture and testing match the shipped behaviour.
10. No hard-rule change was needed to get here.

---

## Phase 1 — Trust and validation (do first)

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] Add `PinItemRequest.isValid` check, re-resolve shortcut, filter `isEnabled && isPinned`, surface accept failure — `PinPolicy` pure helper + 4 host tests; manual case MT-35 still open | DroidDeck/ARK pin flow | `PinPolicy.kt`, `PinShortcutActivity.kt`, `ButterscotchShortcuts.kt` | Host test for decision logic; manual case for foreign/cancelled request |
| [x] Add `dataExtractionRules` excluding prefs, Room DB and covers; covers excluded explicitly rather than moved | Android auto-backup docs, DroidDeck private-path model | `AndroidManifest.xml`, `res/xml/data_extraction_rules.xml` | Resource compiles with the manifest; D2D behaviour still needs a device check |
| [x] Harden WebView: `blockNetworkLoads`, `MIXED_CONTENT_NEVER_ALLOW`, path segment/length caps, 64 MB asset cap, cache clear on destroy, per-game origin port, SVG as octet-stream | Android WebViewAssetLoader/WebSettings docs, security report | `GameWebViewActivity.kt`, `WebPaths.kt`, `SafTreeResolver.kt` | MT-36 must confirm local load still works with `blockNetworkLoads=true` |
| [x] Add a one-shot, TTL'd in-process launch token instead of trusting intent extras | DroidDeck `LauncherHandoff`, COSMIC one-shot handover | `MainActivity.kt`, `RpgMakerRuntimeAdapter.kt` | Pure TTL/one-shot host test |

## Phase 2 — Library lifecycle and scan honesty

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] Persist scan runs with `scanId`, timestamps and counts; mark rows unavailable via `lastSeenScanId` instead of deleting (Room v2 + additive migration) — host tests assert watermark and MISSING reason; MT-39 still open | AntennaPod, DroidDeck phased scan | `library/`, `GameScanner.kt`, `MainActivity.kt` | Room/host test: removed file keeps row and pin order |
| [x] Single-query SAF child listing instead of per-document calls | AntennaPod `FastDocumentFile` | `SafTreeResolver.kt`, `SafGameFolder.kt` | One DocumentsContract query per folder; code reviewed, provider benchmark still needs a device |
| [x] Duplicate detection with a canonical key; flag, never auto-delete | AntennaPod `FeedItemDuplicateGuesser` | `Game.kt`, `GameEntity.kt`, `GameScanner.kt` | Table-driven pure tests |
| [x] Additive migration with defaults; destructive migration replaced before public release | AntennaPod `DBUpgrader`, COSMIC config versioning | `IndieHostDatabase.kt`, `GameEntity.kt` | Migration test preserves user-owned fields |
| [x] Per-root regrant UI: "Folder no longer available — reconnect" rather than empty library | Material Files, Android SAF docs | `FolderRoots.kt`, `GameFolderStore.kt`, `HomeScreen.kt`, `SettingsScreen.kt`, `strings.xml` | Each lost tree is named on Home and in Settings; `Reconnect` replaces that tree and rescans. MT-45 |
| [x] Progressive/cancellable scan on the worker thread; `ScanProgress` events update `scanMessage` | Cinnamon, COSMIC, DroidDeck | `GameScanner.kt`, `MainActivity.kt` | Host test asserts progress and immediate stop on cancel |

## Phase 3 — Navigation and feedback

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] Readiness-gated startup reveal: spinner until the first Room read completes, then the UI even if the read failed | Cinnamon `main.js`, Bazzite preflight | `MainActivity.kt` | No permanent splash; failure still reveals with status |
| [x] Tiered search ranking (label prefix > label substring > package) with stable sort; `AppSectionsTest` covers sections and ranking | Cinnamon `MATCH_ADDERS`, ARK `SettingsSearch`, Lawnchair | `AppSearch.kt`, `AppSections.kt`, `AppsScreen.kt` | Table-driven host tests |
| [x] Urgency/status policy (`FeedbackPolicy`, `FeedbackQueue`) colours status cards and exposes PASS/FAIL/SKIP semantics | Cinnamon `messageTray`, Bazzite diagnostics, DroidDeck device script | `FeedbackPolicy.kt`, `Components.kt`, `HomeScreen.kt` | Host tests for classification, priority and TTL |
| [x] Capability snapshot (home role, Butterscotch installed, SAF grants, WebView) blocks launches with an explanation | Cinnamon capability gating, COSMIC `toggler_maybe` | `CapabilityPolicy.kt`, `MainActivity.kt` | Host test for capability-to-action mapping |
| [x] Recents stay bounded (8 shown, 12 remembered, 3-day window) and now explain on screen that nothing is uploaded | Cinnamon doc-system, Cinnamon privacy panel | `Recents.kt`, `HomeScreen.kt`, `strings.xml` | Existing host tests; privacy caption visible in the row |

## Phase 4 — Accessibility and visual discipline

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] Contrast tests for every text/surface and accent/ink combination — `ContrastTest`; the new `TextMuted` (`#8E96A0`) clears 4.5:1 on every surface | DroidDeck contrast tests | `IndieTheme.kt`, `Contrast.kt`, host test | 4.5:1 floor asserted on all four surfaces |
| [x] Reduced-motion state comes from `Settings.Global.ANIMATOR_DURATION_SCALE` via `Motion.enabled`; no decorative animation ships, so there is no spring, blur or loop to disable | COSMIC open issue, Cinnamon software-render detection | `Motion.kt`, `MainActivity.settingsSnapshot`, host test | Setting respected and shown in Settings; no spring/blur |
| [ ] TalkBack focus order — decorative marks and letter placeholders are hidden from semantics; manual MT-37 and MT-50 still open | Lawnchair/ARK a11y, Cinnamon accessible names | `Shell.kt`, `Components.kt`, `GameWebViewActivity.kt` | Manual a11y checklist in `TESTING.md` |
| [ ] Device-less preview PNG renders; [x] preview state coverage test verifies all key states still have previews | DroidDeck `PreviewRenderTest` | debug/testDebug source sets, `TESTING.md` | PNG rendering deferred until the offline Robolectric jar story is settled |

## Phase 5 — Settings and onboarding (only if user evidence supports it)

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] First-run steps: welcome → home role → SAF grant → scan → pin → launch, with skip and contextual help | Bazzite Portal/preflight, Pop!_OS installer, ARK onboarding | new onboarding composable, `MainActivity.kt`, `strings.xml` | Every step has help and a Back path |
| [x] One Settings screen with dependency-gated rows and versioned prefs | Cinnamon schema, COSMIC config, ARK settings index | `SettingsScreen.kt`, `IndieTheme.kt` | Hidden/disabled states tested; reversible toggles |
| [x] Local diagnostics/privacy screen: what is stored, retention, copy-report action, no upload | Pop!_OS support-panel, Cinnamon privacy, Bazzite `get-logs` | `SettingsScreen.kt`, `strings.xml` | No serial/IMEI/paths/game titles in report |
| [x] Optional physical-key navigation (D-pad/Tab, Escape) — **decided touch-only** for this launcher; Back/Escape closes Apps and every action remains a ≥48 dp touch target | COSMIC `keyboard_nav`, Lawnchair a11y | `Shell.kt`, `AppsScreen.kt` | Decision recorded; revisit only with user evidence |

## Phase 6 — Verification and release hygiene

| Task | Source patterns | Files | Acceptance |
| --- | --- | --- | --- |
| [x] Device script with PASS/FAIL/SKIP, exit codes 0/1/2, device identity, crash-buffer check and fixture cleanup on failure/interrupt | DroidDeck `device-smoke.sh` | `tools/device_checks.sh` | Script syntax and failure path verified locally; baseline run still open |
| [x] Dated device report template with APK SHA, method, per-run table and "Validation and limits" | DroidDeck test reports | `TESTING.md`, `docs/testing/` | No overclaiming |
| [x] Machine-checked engine-route table; [ ] device tier rows still need real measurements | Bazzite `test_builder.py`, COSMIC versioning | `COMPATIBILITY.md`, `CompatibilityTest.kt` | Engine additions caught by host test |
| [x] Release notes checked in with provenance and SHA-256; [x] CI publish gate added as a manual readiness job | DroidDeck `release.yml` | `docs/releases/0.5.0.md`, CI | Publish refuses missing notes |
| [x] CI runs all host tests, gates on `:detect` purity/tracked keys, uploads test reports and aggregates required jobs; [x] publish gate validates notes/SHA/version but never publishes | DroidDeck CI | `.github/workflows/android.yml` | Green on PR; no sign/push without instruction |

---

## Sequencing and dependencies

1. **Phase 1 + Phase 4 first** — they close real trust/a11y gaps and are mostly host-testable.
2. **Phase 2 next** — it changes Room schema and scan behaviour; needs additive migrations before release.
3. **Phase 3** — builds on generation tokens and capability state from phases 1–2.
4. **Phase 5** — evidence-gated; do not add settings/onboarding until usability testing shows a need.
5. **Phase 6** — continuous; each phase adds tests and docs, final gate closes UI/UX.

## Decisions needed from the maintainer

- Approve Phase 1 security changes (especially WebView origin/SVG policy and backup rules).
- Choose recents cap/privacy policy and whether a local diagnostics screen is wanted.
- Decide touch-only vs keyboard/D-pad navigation.
- Decide when destructive Room migration must become additive.
- Approve device verification on the maintainer's workstation with a legal game copy.
- Confirm that "UI/UX complete" does **not** include emulation; see
  [future emulation boundary](../research/future-emulation-boundary.md).
