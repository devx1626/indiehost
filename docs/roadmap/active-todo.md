# Active TODO — UI/UX completion

> **Status:** Live worklist. Update as each item lands; do not close an item without evidence.
> **Constraint:** No `INTERNET`, no Butterscotch fork/link/bundle, no emulation, no game data
> in the repo, `:detect` stays pure Kotlin/JVM, no applicationId/signing changes.

## Integration gate — DONE

- [x] **G1 — Full gate after five merged workstreams.** `gradle test :app:assembleDebug`
      passed: 19 detector + 3 library + 7 runtime + 48 app tests; debug APK built.
      Robolectric PNG rendering could not resolve `ComponentActivity` on this aarch64 host;
      it was backed out and documented in `docs/compose-previews.md`. The state-coverage
      test remains in the gate.

## Done

- [x] **T1 — Device-less preview state coverage** (agent A): four key previews; PNG rendering
      documented as unavailable on this host.
- [x] **T2 — Settings and onboarding surface** (agent B): versioned prefs, settings sheet
      (Library/System/Privacy), gated rows, five-step onboarding, local privacy report.
- [x] **T3 — CI publish gate** (agent C): manual readiness job; no publish performed.
- [x] **T4 — Compatibility device tiers** (agent D): tiers + evidence checklist; no invented numbers.
- [x] **T5 — Device-check script completion** (agent E): `--attest`, restore helpers, SKIP reasons.
- [x] Audit fixes: WebView lifecycle/error overlay, 48dp TextButtons, TalkBack semantics,
      scan RETRY gating, dialog focus, generation counters, capability/onboarding fixes,
      one-shot launch token, 19 audit gaps addressed (remaining P2/P3 items listed below).

## Remaining code-side items (P2/P3, not device-blocked)

- [ ] Hoist `selectedGameId` from HomeUi into MainActivity so the Home key clears the detail dialog.
- [ ] Add `onSaveInstanceState` for drawer query, detail dialog and data.win report.
- [ ] Move hardcoded colours (hero ghost ink, row gradient, WebView scrim) into `IndieTheme` tokens.
- [ ] Move `CapabilityPolicy` reason strings into `strings.xml` instead of mapping English text in MainActivity.
- [ ] Add a load timeout to `GameWebViewActivity` for errors that produce neither `onPageFinished` nor `onReceivedError`.

## Blocked on external inputs

- [ ] **T6 — Run MT-01…MT-41 and `GameDaoTest` on a real device.** Needs working adb, a
      maintainer workstation and legal game copies. Script and cases are ready.
- [ ] **T7 — Fill measured device rows in `COMPATIBILITY.md`.** Needs T6 results.
- [ ] **T8 — Emulation phase.** Separate future project; requires maintainer information and
      explicit spec amendments. Not part of this TODO.

## Done

- [x] Pin validation, backup extraction rules, WebView network/origin/SVG policy.
- [x] Contrast/motion/a11y rules, scan provenance, single-query SAF listing.
- [x] Scan progress/cancel, readiness reveal, duplicate flags, capability/feedback policies.
- [x] CI host-test/hygiene gates, device script contract, recents privacy caption.
