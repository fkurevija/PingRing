# PingRing architecture review

Status: review only. No source changes, no commits, no pushes. Method: static reads plus executed local verification on `master` at `7a50480`. Three exclusive-scope reviewers returned structured findings; their highest-severity claims below were re-read directly by the parent before publishing.

## Verdict

PingRing is not suffering from a distribution/scalability problem. It is a single-process Android app where the same lifecycle event is owned by several in-memory holders, several UI effects, and two global systems (NFC HCE, transport restart). The fix-of-fix churn around NFC join, chat, and CI is consistent with that diagnosis. Recommendation: incremental seams with explicit owners and executable gates — **not** a rewrite or module split.

## Executed baseline

- `./gradlew testDebugUnitTest --console=plain` → **BUILD SUCCESSFUL**, 673 tests across 73 XML files, 0 failures/errors/skipped.
- `./gradlew lintDebug --console=plain` → **BUILD FAILED**, 33 errors (Compose/i18n class).
- `./gradlew jacocoVerify --console=plain` → **BUILD FAILED**, 30+ per-class 80% violations including `data/ranging/DeviceOrientationTracker`, `data/discovery/*`, `data/transport/*`.
- CI (`build-apk.yml:71-75`) runs only `./gradlew test` and `assembleDebug`; no lint, no coverage gate.

## Verified high-severity findings

1. **Replayed connection event re-injects a peer from the previous ring** — `data/TransportEvents.kt:127` uses `MutableSharedFlow<String>(replay = 1)`, owned by a transport instance reused across events; `DiscoveryRepository.kt:647` opens a fresh collector that calls `addConnectedPeer`, requests history, and sends join proof without validating peer membership. Fix: remove replay or add `reset()` called on stop; validate peer against current event.

2. **UWB ranging jobs outlive the peer** — `data/ranging/UwbRangingCoordinator.kt:76-96` only removes map entries in `forgetPeerAddress`/`forgetPeer`, while jobs are launched and stored at `:128-160` and cancelled only by `restart()`/`stop()`. Fix: cancel `activeRangingJobs.remove(peerId)` and any focus job targeting that peer.

3. **CI does not enforce any of its documented quality gates** — `.github/workflows/build-apk.yml:72` runs `test`, not `check`/`jacocoVerify`; `jacocoVerify` fails on a clean tree; `lintDebug` fails with 33 errors but no workflow runs lint. `instrumented-tests.yml:56` sets `continue-on-error: true` and no `pull_request` trigger, though `docs/building.md:87` claims PR coverage. `build-apk.yml:194` deletes and recreates the public `latest` release on every master push without those gates. Fix: add blocking lint + `jacocoVerify` steps, fix exclusions first, then gate `publish-latest`.

4. **Saved Navigation 3 back stack has one non-serializable key** — `ui/navigation/NavKeys.kt:33` declares `AboutKey` without `@Serializable`, unlike every other key; it is pushed at `SettingsDestinations.kt:47`. Fix: annotate and add a key-serialization regression test.

5. **Uncaught-exception handler grows on every Activity creation** — `MainActivity.kt:45-48` calls `Thread.setDefaultUncaughtExceptionHandler` inside `onCreate` with no guard and delegates to `getDefaultUncaughtExceptionHandler()`, which is the previously installed custom handler. Fix: install once in `Application.onCreate`.

6. **Two independent owners activate/deactivate NFC HCE for one invite** — `MainActivity.kt:105-127` and `ui/screens/PingRingCodeBlock.kt:107-131` both call `NfcInviteExchange.activate`/`deactivate` with different tokens for the same host event. `HostSetupScreen.kt:209` renders the code block during the same event. Fix: single event-scoped owner or refcounted activation with one canonical token.

## Systemic patterns

- **State owners duplicated across lifecycle sites:** seven `activeDiscovery*` fields in `DiscoveryRepository.kt:178-184` are checked at `:349-357` and rewritten at `:375-381`; the comment at `:365-373` recounts an earlier teardown bug. Replace with one immutable `DiscoverySessionKey`.
- **Lifecycle operations copy-pasted:** end/leave sequences at `EventDestinations.kt:45-56`, `:122-132`, `EntryDestinations.kt:101-104`; recovery delay rendered by floor in `ConnectionSettingsScreen.kt:70` and ceiling in `ConnectionLostDialog.kt:24`; hardcoded 120_000L default in four UI files (`AppNavigationGraph.kt:79` etc.).
- **UI state with no process-death owner:** join target/progress in `EntryDestinations.kt:134-136` (`remember`, not `rememberSaveable`); `session/InMemoryEventCoordinationRepository.kt:9` holds the whole session in `MutableStateFlow` while `PingRingService.onStartCommand` is `START_NOT_STICKY`.
- **Legacy state leaks between events:** `PeerRadarCoordinator.clearForStop()` at `:125-132` does not clear `rssiFilters` (`:88`); departed marker at `:115` is cleared only on full stop, so a rejoining peer stays unrangeable.
- **Coverage gate configuration is self-defeating:** `app/build.gradle.kts:192` excludes `**/*$*` (verified by agent probe: 581/811 class files, including nested policy classes); single-level exclusion globs at `:315-337` miss subpackages such as `data/settings/` and `data/ranging/`.

## Decision matrix

Weights: correctness 30%, regression safety 25%, maintainability 20%, verification value 15%, effort 10%.

| Option | Score | Rationale |
|---|---|---|
| Incremental seams: explicit owners + gates (recommended) | 90 | Fixes concrete races/leaks first; low blast radius; CI gates make regressions visible |
| Framework-first (Navigation 3saved-state/compose-state rewrite) | 62 | Helps saved-state issues only; does not fix transport/UWB/CI |
| Full rewrite / multi-module Clean Architecture | 45 | High cost, no evidence that process boundaries are the problem |

## Phased plan with executable gates

All commands from repo root.

- **Phase 1 — verification gates before refactor.** Fix `coverageGateExclusions` globs and narrow `**/*$*`; add blocking `./gradlew lintDebug` and `./gradlew jacocoVerify` to CI; make instrumented suite blocking on the release path or explicitly label it advisory. Gate: `./gradlew check` passes locally; temporarily lower a coverage threshold and confirm `jacocoVerify` fails, then restore.
- **Phase 2 — lifecycle seams.** Remove transport replay/clear on stop and cancel UWB jobs in `forgetPeer*`; clear `rssiFilters` and departed markers on new event/connection. Gate: new focused JVM tests for replay-reset, job cancellation, and per-event reset; existing 673 tests unchanged.
- **Phase 3 — single owners for global effects.** One event-scoped HCE owner, one discovery start/stop owner, one `endEvent`/`leaveEvent` helper; install crash handler once in `Application`. Gate: rotation/navigation instrumented test that HCE stays active and discovery survives HostSetup→Radar; new unit test that handler is installed once.
- **Phase 4 — saved state.** `@Serializable` on every NavKey plus serialization test; `rememberSaveable`/key-parameterized join target; session snapshot or explicit "session ended by system" state. Gate: rotation/process-death test with About and join in progress.
- **Phase 5 — policy single-sourcing.** `DiscoverySessionKey`, shared ring-full and recovery-delay formatters, single locale list. Gate: unit tests asserting the duplicated call sites agree.

Method disclosure: static reads of the listed files plus executed `testDebugUnitTest`, `lintDebug`, and `jacocoVerify`; instrumented tests were not run locally (no booted device/emulator), so their claims come from workflow/source reads only.
