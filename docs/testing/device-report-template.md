# Device report — YYYY-MM-DD

> **Status:** Template only. **No measured results are recorded here.**
> **Template created:** 2026-11-28 · **Session date:** `YYYY-MM-DD` (fill one copy per device run)
> **Script:** [tools/device_checks.sh](../../tools/device_checks.sh) · **Protocol:** [TESTING.md](../../TESTING.md) §2.1, §3, §4
> **Attestation:** plain-text file written by `--attest <path>`; attach its path below, not game data.

Copy this file to `docs/testing/device-report-YYYY-MM-DD-<device>.md` for each session.
Fill every cell from the console output or the attestation; write `unmeasured` rather than
guessing. A blank cell means the work was not done, not that it passed.

## 1. Device identity and build provenance

| Field | Value (from the `--attest` file or `adb getprop`) |
| --- | --- |
| Session date / time (UTC) | `YYYY-MM-DDTHH:MM:SSZ` |
| Model (`device_model`) | |
| Brand (`device_brand`) | |
| Device (`device_device`) | |
| Product (`device_product`) | |
| Fingerprint (`device_fingerprint`) | |
| Android release (`android_release`) | |
| API level (`android_api`) | |
| Serial (`device_serial`) | |
| Kernel | |
| Page size | |
| RAM | |
| Home role at start | IndieHost / other |
| Butterscotch version / source | |
| Git commit of the build | |
| Signing key (debug / release) | |
| `apk_sha256` (`app-debug.apk`) | |
| `test_apk_sha256` (`library-debug-androidTest.apk`) | |
| Attestation path | |

## 2. Warm-up and measurement windows

Conditions for every timed window: baseline device, charger disconnected, fixed screen
brightness, no other app in the foreground, no game file copied, no network upload.
Record the raw `TotalTime` / PSS / fps and the window in which it was taken.

| # | Window | Action | Duration / repetitions | Record | Conditions / notes |
| --- | --- | --- | --- | --- | --- |
| W0 | Install and settle | `--install` or `--replace`; open app once, return Home | one settle pass | install result, pins dropped? | `--replace` invalidates pins; test device only |
| W1 | Discarded cold start | `am force-stop` then `am start -W … HOME` | 1, not counted | nothing | warms caches and JIT |
| W2 | Cold start measurement | `am force-stop` then `am start -W … HOME` | 3 runs, report median | `TotalTime`, `WaitTime` | NFR-01 target ≤ 2.0 s |
| W3 | Warm resume | `KEYCODE_HOME` then `am start -W … HOME` | 1 run | `TotalTime` | NFR-02 target ≤ 300 ms; `onNewIntent` path |
| W4 | Apps readiness | tap `Apps`; screen recording or temporary `Log.d` | 1 run | time to stable list | NFR-03 ≤ 1.5 s for ~100 apps; remove temporary log |
| W5 | Idle memory | `dumpsys meminfo com.indiehost.launcher` | after cold start, after Apps, after Home | PSS for each | target ≤ 120 MB idle |
| W6 | Game frame rate | screen recording (`screenrecord` + ffprobe) or benchmarking app | Ruins walk and one battle | fps, audio quality | ≥ 30 fps, clean audio; no in-game overlay |
| W7 | Battery / thermal | `dumpsys batterystats`, `dumpsys thermalservice` | 15-minute session | throttling note | informational; no hard budget |
| W8 | Offline MV launch | airplane mode on; fixture `MVGame` → `Play` | one pass | load result, browser chrome absent | MT-29; synthetic fixture only |

## 3. Ordered run table

Run in this order so later cases see the state created by earlier ones. `Attempted` is
"yes" only when the check actually ran on the device; a script-generated fixture is not a
manual pass. Copy the `Result` values from the console and the attestation.

| Order | Case / check | Command or mode | Attempted | Result | Evidence (attestation key / log line) | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| 01 | Device identity + counters | any mode with `--attest` | yes | PASS | `device_*`, `android_*`, `pass/fail/skip` | |
| 02 | Install debug + test APK | `--install` / `--all` | | | `apk_sha256`, `test_apk_sha256` | |
| 03 | `GameDaoTest` (instrumented) | `--dao` / `--all` | | | `instrumented_tests` | `OK (1 test)` only |
| 04 | Synthetic MV fixture pushed | `--fixture` / `--all` | | | `mt_cases_attempted` (MT-29) | test data, not a game |
| 05 | MT-29 MV offline launch, root + `www/` layouts | manual after 04 | | | screenshot redacted / log | no browser chrome, no copy |
| 06 | MT-30 MZ launch | manual with own legal MZ copy | no | SKIP | `mt_cases_attempted` (MT-30) | reason must be written below |
| 07 | Launch intent + crash buffer | `--launch` / `--all` | | | `mt_cases_attempted` (MT-01, partial) | not a full MT-01 pass |
| 08 | MT-01…MT-13 core launcher | manual protocol | | | | home role, pin, recents, Apps, Back |
| 09 | MT-14…MT-20 files and pins | manual protocol | | | | VM and YYC `data.win` |
| 10 | MT-21…MT-28 SAF and library | manual protocol | | | | legal games folder required |
| 11 | MT-31…MT-36 WebView hardening | manual with legal game | | | | remote blocked, origin isolation |
| 12 | MT-37 and MT-50 accessibility | manual with TalkBack | | | | reduced motion, shell focus, 48 dp targets |
| 13 | MT-38…MT-54 remaining cases | manual protocol | | | | shell, rotation, missing rows, scan cancel, gating |
| 14 | Cold start (W1–W2) | `--perf` | | | `TotalTime` ×3 | median |
| 15 | Warm resume (W3) | `--perf` | | | `TotalTime` | |
| 16 | Apps readiness (W4) | `--perf` + manual | | | | script records SKIP when uninstrumented |
| 17 | Memory (W5) | `--perf` | | | PSS | |
| 18 | Frame rate / audio (W6) | external measurement | | | | |
| 19 | Battery / thermal (W7) | external measurement | | | | |
| 20 | Fixture cleanup | `--clean` | | | `Removed /sdcard/IndieHostDeviceCheck` | library rows untouched |

## 4. Summary

| Metric | Value |
| --- | --- |
| PASS (from attestation) | |
| FAIL (from attestation) | |
| SKIP (from attestation) | |
| Final exit code (0 / 1 / 2) | |
| Cases attempted | `mt_cases_attempted` entries above |
| Manual cases still open | |
| Measurements still unmeasured | |
| Verdict | keep / rework / remove — with reason |

Exit codes: `0` all scripted checks passed, `1` a check failed, `2` a usage or device
problem. A SKIP is never a pass; it means "not applicable on this device" and carries a
printed reason in both the console and the attestation.

## 5. Validation and limits

**Mandatory: do not publish a claim or close a device task until every box is answered.**
Write `n/a` with a reason only where the item truly does not apply.

- [ ] Attestation file is attached by path; date, device identity, both APK hashes,
      counters, exit code and attempted MT cases match this report.
- [ ] Each SKIP has its printed reason copied here, including MT-30:
      `______________________________________________________________`.
- [ ] Automated checks are not counted as manual MT passes. Launch intent + crash-buffer
      (`MT-01` partial) and the synthetic fixture (MT-29) require the manual Play/check
      steps before either case is marked PASS.
- [ ] Only synthetic HTML/JS from the script was pushed. No `data.win`, `game.droid`,
      `*.love`, `*.rpy*`, save, cover art or screenshot of copyrighted art is in the
      report, the attestation, the APK or `git status`.
- [ ] No network was used to make a claim: the script made no upload or push, and games
      were launched offline where the case requires it.
- [ ] All numbers come from the stated measurement window and cite raw `adb` output;
      `unmeasured` cells stay `unmeasured`. No rounded guess is presented as a result.
- [ ] The build container cannot run these checks (broken `adb`, wrong uid, no authorised
      key, no legal game copy). Results here come from a maintainer workstation only.
- [ ] Limits still open: MZ needs a legal copy; encrypted `.rpgmvp`/`.rpgmvo` assets are
      not decrypted; fps has no in-game instrumentation; work profiles and multi-user
      devices are untested; Butterscotch performance cannot be validated in an emulator.
- [ ] Device state restored: the fixture was removed with `--clean` or by the trap, any
      snapshotted property was restored, and pins/storage changes are documented above.
