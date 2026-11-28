# Live UI sessions on CI runners — 2026-11-28

The owner asked for a full UI pass with
[ui-test-actions](https://github.com/ui-test-actions/ui-test-actions), with all builds and tests
running in GitHub Actions only. `.github/workflows/live-ui.yml` is a manual workflow. It builds Veyra for one
target, starts it, and keeps a live session open through ui-test-actions `v4.1.0`, pinned at
`e22f6c35fe6ca50a83890f54e4a6ec29ef0e2951`.

| Target | Runner | App under test |
| --- | --- | --- |
| Linux | `ubuntu-24.04` | `createDistributable` launcher, PulseAudio null sink |
| Windows | `windows-2022` | `createDistributable` `Veyra.exe` |
| macOS | `macos-15` (Xcode 26.0.1) | `createDistributable` `Veyra.app` executable |
| Android | `ubuntu-24.04` | debug APK on a KVM emulator, API 35 `google_apis` x86_64, `pixel_6` |
| iOS | `macos-26` (Xcode 26.4.1) | `scripts/build-ios.sh simulator` app on an iPhone simulator |

The client creates a one-time token locally. It passes only the token's SHA-256 digest
(`token_sha256`). The session publishes its connection details as a short-lived artifact. The
app's stdout and stderr, Android logcat and the iOS unified log are uploaded as
`live-ui-logs-<target>-<attempt>` (kept for 3 days). The workflow has read-only contents
permission and checks out without retained credentials. It runs on standard free runners only.

## What these sessions are and are not

- The sessions are **emulator/simulator runs and CI-desktop runs**: an Android emulator, an iOS
  simulator, and the Linux, Windows and macOS runner desktops. They are not physical-device verification.
- **Online playback cannot be verified on CI.** YouTube answers the runners' datacenter addresses with
  an access/bot restriction. Veyra reports it as "This source requires access that is not
  available" and does not bypass it (D005 and the standing compliance rules). Playback, crossfade
  and download completion therefore still need an owner device check.
- Search, discovery and metadata do reach the network from the runners.

## Problems found and fixed

| Area | Observed live | Fix |
| --- | --- | --- |
| macOS packaged app | Every `createDistributable`/DMG build showed "Veyra could not start". The new diagnostic named `ENGINE` at `DesktopNativeRuntime.prepare`, the whole-archive pin check. | Compose's macOS packaging always ad-hoc signs each `.dylib` in classpath JARs and rewrites the JAR, so the pinned libmpv archive could never match. Bundles now also carry the resolved archive byte-for-byte as an application resource, and the runtime prefers it. The pin and its check are unchanged. |
| Desktop diagnostics | Startup failures printed only `desktop_services_initialization_failed`. | Stderr now names the failing slot, the exception types and the first Veyra frame, never messages; the thrown failure stays sanitized. |
| macOS session logs | `open -a` detached the app from the captured output. | The workflow runs the bundle executable directly. |
| Windows small screen | On 1024×768 the fixed 1180×820 window started past the right and bottom edges. | The first window is clamped to the usable screen and centered. |
| Android keyboard | The bottom navigation bar rode on top of the keyboard and halved the space left for results. | The Material bar steps aside while the keyboard is up, as the iOS tab bar already did. |
| Search focus | Ctrl/Cmd+K reached Search but left focus on the rail. The field is a `LazyColumn` item, so a single `requestFocus()` ran before the field was attached and the failure was swallowed. | Focus requests wait until the field is attached; clearing the query keeps the caret. |
| Android discovery | On the first launch, before the emulator network was up, Home showed a network error. | The first discovery page is retried after 3 s and then 6 s while the request is still current. |
| Mixed Arabic/Latin metadata | " · " segments were reordered by the bidi algorithm. | Each segment is isolated (FSI…PDI) and the line follows the layout direction. |
| Header and Home | The title was duplicated in the header and the page, Settings had a back arrow beside the rail, and Home had a redundant subtitle. | The header shows Back and a title only on nested screens. Home has one heading. Settings is top-level when the rail shows it. |
| Empty states | Library and Podcasts showed both an empty-state button and a duplicate primary action. | The duplicate buttons were removed. |
| Playlist tiles | The rounded tile clipped the first glyph of the label. | The labels are inset. |
| Player error | The error, a "Paused" chip and full-size artwork competed for space. | While an error is shown, the artwork shrinks and the redundant chips are hidden. |
| iOS | Native UISlider/UISwitch overlays could draw over the status bar while content scrolled. | The content area clips to its bounds. |
| Android playback CPU | The position sampler ticked every 250 ms even while paused or idle. | It suspends until the active deck is playing or buffering. |

## Evidence by target

Screenshots and raw session logs are in the ignored `.work/uita/` folder. Results recorded here:

- **Android emulator** (`68c74d3`): Home, Search with the keyboard focused, an Arabic query
  (`أم كلثوم`) with correctly ordered mixed metadata, the restricted-source error in the mini
  player, and Settings. The keyboard overlap was found here and fixed in `39296ab`; that fix is
  verified by unit/compile CI only, not yet in a new emulator session.
- **Windows runner desktop** (`68c74d3`): Home with the rail, Ctrl+K with Arabic input, live results.
  The window overflow was found here and fixed in `7fa4991`; that fix is verified by unit tests only.
- **Linux runner desktop** (`a637b2d`): The app started with the audio-test system libraries. The
  bidi, header and Home changes rendered as intended.
- **iOS simulator** (`1479bcb`): Arabic/RTL layout. The status-bar overlap fix (`82cf618`) has not been
  observed in a new simulator session.
- **macOS runner desktop**: the startup failure was reproduced on `68c74d3` and `15e3b2d`. On
  `09fd482` the packaged `Veyra.app` started, opened inside a 1024×768 screen, focused the search field on
  Cmd+K and showed live results. The DMG installer path was not exercised.

## Running a session

1. Create a token and its digest locally:
   `openssl rand -hex 32 > token; tr -d '\n' < token | openssl dgst -sha256`.
2. Run **Veyra live UI session** with `target`, `token_sha256` and `duration_minutes`.
3. Download the `ui-session-*` artifact. Connect with ui-test-actions' `agent.py`, using the
   connection file and `--token-file`, and run it with `python3 -I`.
4. Cancel the run when finished; the log artifact is uploaded on cancellation too.

On macOS runners, a "Python wants to find devices on local networks" prompt can appear over the
app. Choose **Don't Allow**; the session does not need it.
