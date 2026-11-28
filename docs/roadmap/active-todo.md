# Active TODO — UI/UX completion

> **Status:** Live worklist. Update as each item lands; do not close an item without evidence.
> **Constraint:** All work stays within the existing hard rules — no `INTERNET`, no
> Butterscotch fork/link/bundle, no emulation/Wine/x86 translation, no game data in the
> repository, `:detect` stays pure Kotlin/JVM, no applicationId/signing changes.

## In progress

- [ ] **T1 — Device-less PNG preview rendering.** Add Robolectric-based preview render test
      that writes handheld + portrait PNGs and fails on exceptions/flat colour. Owner: agent A.
- [ ] **T2 — Settings and onboarding surface.** One settings sheet and a minimal first-run
      flow (home role → SAF grant → scan → pin → launch), with help and Back paths. Owner: agent B.
- [ ] **T3 — CI publish gate.** Workflow job that refuses to publish without checked-in
      release notes and a successful required-check run. Owner: agent C.
- [ ] **T4 — Compatibility device tiers.** Add supported/degraded/unsupported tier template
      and measurement checklist to `COMPATIBILITY.md`. Owner: agent D.
- [ ] **T5 — Device-check script completion.** Snapshot/restore traps, attestation template,
      and full PASS/FAIL/SKIP reporting. Owner: agent E.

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
