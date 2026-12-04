# Active TODO — UI/UX completion

> **Status:** Live worklist. Update as each item lands; do not close an item without evidence.
> **Constraint:** No `INTERNET`, no Butterscotch fork/link/bundle, no emulation, no game data
> in the repo, `:detect` stays pure Kotlin/JVM, no applicationId/signing changes.

## Integration gate — DONE

- [x] **G1 — Full gate after five merged workstreams.** `gradle test :app:assembleDebug`
      passed: 19 detector + 3 library + 7 runtime + 65 app tests; debug APK built.
      Robolectric PNG rendering could not resolve `ComponentActivity` on this aarch64 host;
      it was backed out and documented in `docs/compose-previews.md`. The state-coverage
      test remains in the gate.

## Done

- [x] **T1 — Device-less preview state coverage** (agent A): seven shell/screen previews;
      PNG rendering documented as unavailable on this host.
- [x] **T2 — Settings and onboarding surface** (agent B): versioned prefs, Settings screen
      in the shell (Library/System/Privacy/About), gated rows, five-step onboarding, local
      privacy report.
- [x] **T3 — CI publish gate** (agent C): manual readiness job; no publish performed.
- [x] **T4 — Compatibility device tiers** (agent D): tiers + evidence checklist; no invented numbers.
- [x] **T5 — Device-check script completion** (agent E): `--attest`, restore helpers, SKIP reasons.
- [x] **T9 — 0.5.0 desktop shell**: `ShellState` reducer, contextual top panel, floating
      dock, compact Continue card, Library readiness groups, alphabetical Apps overlay,
      grouped Settings, graphite/amber tokens, original vectors and amber launcher icons.
      Host gate green; `0.5.0` signed APK prepared locally, not tagged or published.
- [x] Audit fixes: WebView lifecycle/error overlay, 48dp TextButtons, TalkBack semantics,
      scan RETRY gating, dialog focus, generation counters, capability/onboarding fixes,
      one-shot launch token, 19 audit gaps addressed (remaining P2/P3 items listed below).

## Code-side items — done

- [x] `detailGameId` is owned by `MainActivity`; the Home intent clears the detail dialog.
- [x] `onSaveInstanceState` restores the shell screen, Apps overlay, detail dialog, Settings
      return, onboarding open/step and the finished data.win report. An in-flight data.win
      check is not resumable across rotation and comes back empty, which is the honest state.
- [x] `CoverGradientStart/End` and `WebScrim` replace the old hardcoded colours.
- [x] `CapabilityPolicy.cannotLaunchReason` returns `CapabilityFailure`; `MainActivity` maps
      the enum to `strings.xml` and no longer matches English text.
- [x] `GameWebViewActivity` fails a page after 12 s if it produces neither
      `onPageFinished` nor `onReceivedError`, and cancels the timeout on destroy.
- [x] Informational status lines expire after 8 s; warnings and blockers persist. The
      generation guard stops an old timer from clearing a newer message, and rotation
      re-arms the timer for a restored info line.
- [x] Settings switch rows are one TalkBack node (`toggleable` + `Role.Switch`) with a
      48 dp minimum height instead of separate row/switch targets.
- [x] Per-root SAF reconnect: a revoked tree is named on the home screen and in Settings;
      `Reconnect` replaces that tree and rescans. Four host tests cover the URI label
      helper; MT-45 is the device case.

## Blocked on external inputs

- [ ] **T6 — Run MT-01…MT-54 and `GameDaoTest` on a real device.** Needs working adb, a
      maintainer workstation and legal game copies. Script and cases are ready.
- [ ] **T7 — Fill measured device rows in `COMPATIBILITY.md`.** Needs T6 results.
- [ ] **T8 — Emulation phase.** Separate future project; requires maintainer information and
      explicit spec amendments. Not part of this TODO.

## Earlier done

- [x] Pin validation, backup extraction rules, WebView network/origin/SVG policy.
- [x] Contrast/motion/a11y rules, scan provenance, single-query SAF listing.
- [x] Scan progress/cancel, readiness reveal, duplicate flags, capability/feedback policies.
- [x] CI host-test/hygiene gates, device script contract, recents privacy caption.
