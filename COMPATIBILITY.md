# Compatibility matrix

> **Status:** Template only. **No measured results are recorded here.** The container used
> to prepare M1–M3 has no working `adb`, no legal game copy and no device, so no fps, boot
> time, audio-quality or thermal number in this project is backed by a measurement yet.

This file is the single table for device claims. Copy the header, fill one row per
game/device pair, and commit **device data only**. Never commit game files, save files,
cover art extracted from games, or screenshots of copyrighted art.

## Engine routes

| Engine | Route | Hosting tier | Evidence |
| --- | --- | --- | --- |
| GameMaker VM (WAD 8–17) | Butterscotch shortcut handoff | unmeasured | MT-05, MT-23 |
| RPG Maker MV | Offline WebView | unmeasured | MT-29 |
| RPG Maker MZ | Offline WebView | unmeasured | MT-30 |
| Ren'Py | Detected, not hosted | unsupported — no hosted route | ADR-0008, MT-34 |
| LÖVE | Detected, not hosted | unsupported — no hosted route | ADR-0009, MT-34 |
| ScummVM | Detected, not hosted | unsupported — no hosted route | ADR-0010, MT-34 |

`CompatibilityTest` asserts this table still covers every `Engine` value, including
`UNKNOWN`, which has no route and is unsupported by definition. A tier here describes
**hosting**, not whether detection recognises a folder: "detected, not hosted" is
`unsupported`, never `degraded`, until a runtime adapter exists and is device-verified.

## Table

| Device | Android | RAM | Engine | Game | WAD / version | Walk fps | Battle fps | Audio | Boot time | Notes |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Helio A22 (baseline) | — | — | GameMaker VM | Undertale 1.08 | 16 | unmeasured | unmeasured | unmeasured | unmeasured | M0 playable per device owner; no numbers |
|  |  |  |  |  |  |  |  |  |  |  |

## Tier definitions

Tiers apply to a **device / engine / build combination**, not to IndieHost as a whole. A
row with an `unmeasured` cell has **no tier**: missing evidence is neither a pass nor a
failure. Only the maintainer assigns tiers here, after device evidence exists.

| Tier | Meaning |
| --- | --- |
| **supported** | Launches and stays usable on this exact device and build; the full [evidence checklist](#evidence-checklist) is present, every applicable MT case in [TESTING.md](TESTING.md) §3 passes, and every applicable performance figure meets the budget in [spec.md](spec.md) §11 (including NFR-04 for games). |
| **degraded** | Launches and is usable, but at least one applicable budget is missed, or one non-blocking MT case fails or is skipped. The specific limitation is named in `Notes` and, where engine-wide, in the [Engine routes](#engine-routes) tier. An unmeasured figure stays `unmeasured`; it never becomes a passing number. |
| **unsupported** | No hosted route exists for the engine, **or** a hard gate failed on this device/build: cannot install, cannot launch, crash on launch, a detector blocker (YYC/GMRT build, missing `CODE` chunk, WAD 18), or a required MT case that fails with no workaround. This is an explicit failure, not an untested device. |

### Entry criteria (what promotes a row)

- **unmeasured → degraded:** a complete [evidence checklist](#evidence-checklist) exists
  and at least one hosted-route launch case passes — MT-05 or MT-23 for GameMaker VM,
  MT-29 for MV, MT-30 for MZ. Name the limitation that keeps the row out of `supported`.
  A confirmed launch is enough for `degraded`; the fps and boot cells stay `unmeasured`
  until they are actually measured.
- **degraded → supported:** every applicable MT case passes (MT-01…MT-06 and
  MT-14/MT-15 on the baseline, the engine's launch case above, and the cases listed in
  [TESTING.md](TESTING.md) §6); a `SKIP` is allowed only with a stated reason in `Notes`.
  The cold-start median of three runs, warm resume, drawer readiness and idle PSS are
  recorded and within [spec.md](spec.md) §11; walk/battle fps and audio meet NFR-04.
  The device identity and the exact APK SHA-256 in the row match the build tested.
- **any tier → unsupported:** a hard gate is reproducible with the same evidence, or the
  engine has no hosted route. Record the failing case ID, the exact error or crash output
  and the build SHA-256; do not generalise from one game to a whole engine without naming
  both.
- **supported/degraded → unmeasured:** a change to the build, runtime version, OS or
  device invalidates the evidence. Clear the affected cells to `unmeasured` and
  re-measure; never carry a number forward to a new SHA-256.

An engine's tier may be no higher than the lowest tier of the device rows that justify
it: one `supported` row does not make the engine `supported` if another row is
`degraded`. With no device rows at all the tier stays `unmeasured`; an engine with no
hosted route is `unsupported` by definition, whatever the detector reports.

## Evidence checklist

Copy these fields into `Notes` (or a short sub-block under the table) when promoting a
row. A row missing any of them cannot be promoted above `unmeasured`.

- [ ] Device model and SoC (`ro.product.model`, `ro.product.board`).
- [ ] Android version and API level (`ro.build.version.release`, `ro.build.version.sdk`).
- [ ] RAM (total from `dumpsys meminfo`, or the device's stated RAM).
- [ ] Butterscotch version and install source (GameMaker VM rows only; `n/a` otherwise).
- [ ] IndieHost APK SHA-256 of the exact build tested (debug or signed).
- [ ] Measurement date (YYYY-MM-DD).
- [ ] MT case IDs run, each with PASS / FAIL / SKIP; every `SKIP` has a reason.
- [ ] Method for every number: `tools/device_checks.sh --perf` raw output for cold start,
      warm resume and PSS; screen-recording frame count or a named benchmark app for fps;
      `dumpsys batterystats`/`thermalservice` for the 15-minute battery/thermal note.
- [ ] Conditions: charger disconnected, brightness fixed, no foreground apps
      ([TESTING.md](TESTING.md) §4).
- [ ] Median of three cold-start runs, not the fastest run.
- [ ] No game files, saves, extracted art, secrets or personal device paths in the commit.

An `unmeasured` cell means "not measured" even when the rest of the row has evidence.

## Required rows before M4 can close

- [ ] Five GameMaker VM titles spanning WAD 8–17 on the baseline device.
- [ ] At least one MV title and one MZ title launched from a scanned SAF folder.
- [ ] A Ren'Py, LÖVE and ScummVM row marked "detected, not hosted" with the ADR link.
- [ ] Cold start, warm resume and drawer readiness recorded on the baseline.
- [ ] Idle PSS and a 15-minute battery/thermal note.

On a workstation with a connected phone, `tools/device_checks.sh --perf` prints the raw
cold-start, warm-resume and memory output to copy into this table; it also pushes a
synthetic MV fixture for the offline WebView check. See [TESTING.md](TESTING.md) §2.1.

Use the protocol in [TESTING.md](TESTING.md) §4. Record the median of three cold-start runs
and the actual `adb` output where possible; do not round a guess into a claim. Game fps must
be measured externally (screen recording frame count or a benchmarking app) — IndieHost has
no in-game overlay.

### Measurement request — fill after `tools/device_checks.sh --perf`

Do not transcribe from memory. Paste the script's raw output verbatim (trim only unrelated
log lines), take values only from that output, then copy them into a results row. Leave
every field you did not measure as `unmeasured`.

```
Device:            <ro.product.model / ro.product.board>
Android / API:     <ro.build.version.release / ro.build.version.sdk>
RAM:               <total from dumpsys meminfo>
IndieHost build:   <version> (<debug / signed>), SHA-256 <hash of exact APK tested>
Butterscotch:      <version + install source, or n/a>
Date:              <YYYY-MM-DD>
Conditions:        <charger disconnected, fixed brightness, no foreground apps>
MT cases:          <IDs + PASS/FAIL/SKIP + reason for each SKIP>

--perf raw output:
=== cold start (three runs; record TotalTime and WaitTime, report the median) ===
  run 1: TotalTime <unmeasured> ms, WaitTime <unmeasured> ms
  run 2: TotalTime <unmeasured> ms, WaitTime <unmeasured> ms
  run 3: TotalTime <unmeasured> ms, WaitTime <unmeasured> ms
  median TotalTime: <unmeasured> ms   (budget <= 2.0 s, NFR-01)
=== warm resume (record TotalTime) ===
  TotalTime <unmeasured> ms           (budget <= 300 ms, NFR-02)
=== idle memory (record PSS) ===
  PSS <unmeasured> MB                 (budget <= 120 MB, spec section 11)
=== drawer readiness (separate method; TESTING.md 4.3) ===
  <unmeasured> ms                     (budget <= 1.5 s for ~100 apps, NFR-03)
=== game fps / audio (separate method; TESTING.md 4.5) ===
  walk <unmeasured> fps, battle <unmeasured> fps, audio <unmeasured>
  method: <screen recording + frame count / named benchmark / runner overlay>
=== 15-minute battery / thermal (TESTING.md 4.6) ===
  <unmeasured>                        (informational; no hard budget yet)
```

Row to add to the **Table** above once the values exist (delete this template afterwards;
it is not a result row). `Boot time` is game boot time, not launcher cold start — keep it
`unmeasured` unless it was measured separately:

```
| <device> | <Android / API> | <RAM> | <engine> | <title + version> | <WAD or n/a> | unmeasured | unmeasured | unmeasured | unmeasured | <method, MT IDs, date, APK SHA-256, tier + limitation> |
```

## Known-bad and unsupported configurations

None recorded. An empty section means "not tested", not "works everywhere". A device that
is not listed here gets **no special treatment and no automatic fixups**: IndieHost has no
device allow-list, no per-model workarounds and no detection-based performance tweaks. An
unlisted device is treated like any other Android device — no compatibility guarantee, no
silent downgrade and no automatic fix. A bug report adds evidence; it does not create a
fixup or promote a tier. Do not infer a tier from a similar SoC, a similar device or
another row.

Unsupported by design (no hosted route, no fixup planned):

- GameMaker YYC/GMRT builds — missing `CODE` chunk; WAD 18 is a blocker, not a challenge.
- Ren'Py, LÖVE and ScummVM — detected and explained in the UI; no runtime adapter.
- Unity, Godot and Unreal — per-platform native binaries, nothing portable to re-host.
- `UNKNOWN` folders — not a game, no route.

A device with a reproducible hard gate will be listed here with model, Android/API, build
SHA-256, failing MT case ID and the exact error. Absence from this list is not a pass.

## Claim policy

README, [spec.md](spec.md) §11 and release notes may state a number only when it appears
in this table with a device, Android version and measurement method. "Runs at a usable frame
rate" is the Milestone 0 report from the device owner, not a measured fps figure.

The same rule applies to tiers: a document may call a device/engine `supported` or
`degraded` only if this file assigns that tier with a complete evidence checklist and the
matching APK SHA-256. A `degraded` claim must carry its named limitation; an `unsupported`
claim must name the hard gate or the missing route. An `unmeasured` row supports no claim,
and a green compile is never device evidence.
