# CruizTV upstream baseline

Reviewed 28 November 2026 for Phase 0 against architecture v1.0 and the StreamNest handoff. Use TV Bro 3.1.0, generic WebView debug, as the reference for the first CruizTV change. The unchanged application builds, passes its selected regression suites and plays a controlled web video on a physical TCL. The proof covers local HTML5 playback. Compatibility with the owner's streaming sites remains open.

## Source and configuration

| Item | Verified value |
| --- | --- |
| Fork | `https://github.com/pekmah/cruiztv.git`, branch `master`, import `3e955b4bdd77213407dc05b5bf74362a0016f993` |
| Upstream | `https://github.com/truefedex/tv-bro.git`, commit `6722f1c3bafd4833e5e866d51ddcaa47def540de`. Both commits have tree `42c00d7927de68bd6a05b165e445da465dbe00d0`. The import has its own commit history. |
| Release identity | The successful 3.1.0 release job ran at that upstream SHA. The public tag `v3.1.0` resolved to `02888311497450343aadb5a4c857d82acc268f28`, which declares 3.0.7 (85). Use the full build SHA to reproduce 3.1.0 (86). [Release run](https://github.com/truefedex/tv-bro/actions/runs/45863058080) |
| Toolchain | Gradle wrapper 9.9.2, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.6, JetBrains JDK 21 for the daemon. On this Mac the wrapper launcher was Azul JDK 17.0.16. SDK platform 37.1, target 37. [Version catalog](../gradle/libs.versions.toml) |
| Variant | `genericGeckoExcludedDebug`, system WebView, minimum API 24 (Android 7), debug ID `com.phlox.tvwebbrowser.dev`. AndroidX WebKit 1.18.0, Room 2.8.5, Media3 1.11.1. Gecko is a separate build with minimum API 26. Optional release splits cover armeabi-v7a, arm64-v8a and x86_64. |
| Gradle graph | `:app` depends on `:app:common` and `:adblock`. Only Gecko-included variants add `:app:gecko`, which depends on `:app:common`. `buildSrc` convention plugins set the Android SDK configuration. Upstream uses XML, Android Views and View Binding. Compose is a Phase 1 dependency. [Modules](../settings.gradle.kts) · [Variants](../app/build.gradle.kts) |

The inputs were the root architecture, inherited root agent guide, its CLAUDE.md pointer, design agent guide and README, all four files in `06-specs`, and the 31 references in `01-screens` through `05-reference`. CruizTV is the working product name. The spec gives actual upstream capabilities and security constraints precedence over the artwork. Its eight-phase plan supersedes the handoff's six-phase plan. The design handoff and architecture were supplied locally. A fresh checkout at the import SHA needs those inputs separately. [Architecture](../ARCHITECTURE.md) · [Design handoff](design/README.md)

## Build and regression evidence

Built a fresh export of the fork import on the external volume with the existing SDK and dependency cache. All 98 tasks in the first invocation executed. Both invocations exited 0. Compiler and Gradle deprecation warnings were present. The generated APK advertises the Leanback launcher, version 3.1.0 (86), min SDK 24 and target 37.

Run from the fork root on macOS with the SDK configured, using the external checkout for the working directory and test temporary files. Offline mode requires the dependencies to have been downloaded previously. For a first build on a new machine, omit `--offline`.

```sh
mkdir -p build
baseline=$(mktemp -d "$PWD/build/phase0.XXXXXX")
git archive 3e955b4bdd77213407dc05b5bf74362a0016f993 | tar -x -C "$baseline"
cd "$baseline" || exit 1
mkdir -p tmp
export TMPDIR="$PWD/tmp"
./gradlew --offline --max-workers=2 :app:tasks --all
./gradlew --offline --max-workers=2 :app:assembleGenericGeckoExcludedDebug :adblock:testDebugUnitTest :app:common:testDebugUnitTest
JAVA_TOOL_OPTIONS="-Djava.io.tmpdir=$PWD/tmp" ./gradlew --offline --max-workers=2 :app:testGenericGeckoExcludedDebugUnitTest
```

The actual export was in `build/phase0.rSp7wh`. The clean assembly plus library tests took 2m 17s, followed by 2m 22s for the app tests. Gradle listed the matching assemble, install, test and lint tasks. The APK relative to the export is `app/build/outputs/apk/genericGeckoExcluded/debug/app-generic-geckoExcluded-debug.apk`. Its SHA-256 for this run was `5728c4d2598aafec8e0b331d4217441ca5bc22e919035c82d4d9f8e5c88de1f2`. Local debug signing can change that digest across machines.

| Suite | Passed | Failed | Skipped | Scope |
| --- | ---: | ---: | ---: | --- |
| Generic WebView app | 916 | 0 | 1 | Includes browser lifecycle with a fake engine, TV controls, Room migrations, playback decisions and network services. The external favicon test is explicitly ignored. |
| Shared library | 48 | 0 | 0 | Common configuration, networking and media helpers. |
| Ad blocker | 120 | 0 | 3 | The real-list parser, oracle comparison and benchmark require extra inputs. |
| Total | **1,084** | **0** | **4** | Counts from the three Gradle JUnit XML directories. |

The earlier main-suite failure on the internal disk occurred during temporary-file creation and report writing. Re-running on the external volume resolved it. These results apply to the selected debug variant. Release lint, R8, signing and optional Gecko compatibility have separate gates.

## TV evidence

The connected device identified itself as TCL **Smart TV Pro** (device G08), Android 12 / API 31, 32-bit armeabi-v7a and armeabi. System WebView was `com.google.android.webview` 157.0.8103.50. Android reported a 3840×2160 physical panel, 1920×1080 override and 320 dpi, yielding a 960×540 dp viewport. RAM at sampling was 2,463,292 KiB total and 824,416 KiB available. The IR input driver advertises directional keys, OK and Menu. Physical handset labeling and manual key feel still require an operator check.

Installed this build using `adb install -r` and started its declared Leanback activity. A fixture served on host loopback and forwarded to device loopback with ADB returned HTML and a locally generated 14-second H.264 clip. The page reported advancing to 2.0473 s, the screenshot showed playback in progress, and the controls subsequently showed the end of the clip. Back from content opened the upstream toolbar. D-pad Right moved focus from the address field to the microphone control. These key events came from ADB on the real TV. [Playing clip](baseline/tcl-playback.png) · [Toolbar after Back](baseline/tcl-browser-toolbar.png) · [Focus after Right](baseline/tcl-toolbar-focus.png)

One cold Leanback start following process stop took 4,239 ms (`am start -S -W`, TotalTime). A separate warm launch took 3,374 ms. System samples after the exercise reported 190,951 KiB app PSS and 608 janky frames out of 15,724 (3.87%) in the process counters. These are debug activity launch times and cumulative frame statistics. Measure time to first usable launcher focus and a fixed interaction window once Phase 1 exists. Owner-supplied sites, live/DVR, DRM-specific behavior, sustained playback and manual remote acceptance remain pending.

The Android TV API 31 arm64 emulator used the 720p hardware profile (1280×720, 213 dpi) and its bundled WebView 91.0.4472.114. A first `am start -W` timed out during fresh emulator startup. ActivityTaskManager later reported the activity displayed after 34.471 s. On repeat cold launch it returned OK in 7.281 s. The emulator loaded the controlled clip, reported media time 2.181618 s, and rendered a second local page. Back revealed the browser toolbar. This older provider exercises a different browser configuration from the TCL, including lack of WebView multi-profile support. [Emulator navigation and toolbar](baseline/emulator-navigation.png)

To repeat the device check with a local HTML page and test media, start an HTTP server bound to host loopback, select the exact serial from `adb devices -l`, and run from the build export. For this example, set `TV_SERIAL` to that serial and serve the fixture on host port 55910. The device port 45873 must be free.

```sh
apk=app/build/outputs/apk/genericGeckoExcluded/debug/app-generic-geckoExcluded-debug.apk
activity=com.phlox.tvwebbrowser.dev/com.phlox.tvwebbrowser.activity.main.MainActivity
adb -s "$TV_SERIAL" install -r "$apk"
adb -s "$TV_SERIAL" reverse --no-rebind tcp:45873 tcp:55910
adb -s "$TV_SERIAL" shell am start -W -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER -n "$activity"
adb -s "$TV_SERIAL" shell am start -W -a android.intent.action.VIEW -d http://127.0.0.1:45873/ -n "$activity"
adb -s "$TV_SERIAL" shell input keyevent KEYCODE_BACK
adb -s "$TV_SERIAL" shell input keyevent KEYCODE_DPAD_RIGHT
adb -s "$TV_SERIAL" reverse --remove tcp:45873
```

## Integration map

Paths below are relative to the Kotlin package `com/phlox/tvwebbrowser` under the named module's `src/main/java`. Existing symbols in this table refer to the upstream pin.

| Responsibility | Existing owner | CruizTV integration |
| --- | --- | --- |
| Boot, navigation and shell | App `TVBro.initWebEngineStuff` registers the build-selected provider. `activity/main/MainActivity` chooses `TvShell` or `PhoneShell`, initializes the engine and supplies the tab view host. `BrowserShell` is the UI boundary. | Mount the TV launcher/chrome through a ComposeView in the TV host. Use a small launcher route stack with stable route and focus IDs. Preserve the current container, lifecycle and phone path. |
| Browser/session | Common `webengine/WebEngine`, `WebEngineFactory` and `model/BrowserTab`. App `browser/BrowserController` owns the tab list, lazy view creation/attachment, serialized persistence and history. `currentTabState` is persistent UI state, `uiEvents` has a single consumer. | Adapt the current controller through an activity-scoped bridge. Deliver actions once. Forward events from the existing collector so overlays cannot steal progress or popup events. Keep engine objects out of ViewModels and composables. |
| Browser commands | `BrowserCommands`, `BrowserController.goBack/goForward/reload/stopLoading`, `TvShell.reloadOrStop`, `BrowserUiEvent.Progress` and `CurrentTabState.loading/canGoBack/canGoForward`. Upstream Home navigates to the configured web homepage. | Return Dashboard to the launcher's saved route without replacing the loaded page. Resolve saved URLs separately from search. Keep browser history and toolbar actions scoped to the active tab. |
| Input and Back | Common `utils/DPADNavigationEventsAdapter`, `BackNavigationEventsAdapter`, `widgets/cursor/CursorLayout` and the virtual cursor delegate. App `singleton/shortcuts/ShortcutMgr`, `MainActivity.screenBackDispatcher`, `TvShell.registerBackCallbacks`. | Hand focus explicitly between the launcher, toolbar, page and video. Route a modal dismissal through the existing screen dispatcher. Preserve IME → overlay → fullscreen → chrome → page history → launcher priority and restore the invoking control. |
| Fullscreen and playback | `webengine/webview/WebViewEx` receives custom-view callbacks and releases the callback on hide. `WebViewWebEngine` forwards to `activity/main/TabUiHost`, then `MainActivity` and `TvShell`. `VideoModeController`, `PlayerChoice`, `player/NativePlayer` and `PlayerTracks` implement existing page/native playback paths. | Keep the live page attached and one owner of the active surface. Bind play/seek/track/speed only to the active path's reported capabilities. Website-native fullscreen remains the fallback. Upstream native state omits duration for live media. A Go Live command, DVR range and episode navigation need positive evidence before display. |
| Filtering, settings and downloads | `:adblock` compiles rules. App `browser/adblock/AdBlockService`, `FilterListsStore`, `browser/PopupBlockPolicy`, `CurrentTabState` and `BrowserUiEvent.PopupBlocked` expose policy and actual events. Common `Config` uses SharedPreferences. `SettingsNavigator`, `DownloadsNavigator` and `service/downloads/DownloadService` supply existing flows. | Read actual effective state from the active tab. Rate-limit non-focus-stealing notices. Keep popup policy separate from ad filtering. Reuse settings, user-initiated download handling and profile restrictions. |
| Storage | App `singleton/AppDatabase`, schema 32, owns tab, host, history, favorites and download DAOs. The kids profile uses its own database and tab files. `data/FavoritesRepository`, `HistoryRepository`, `HostConfigRepository` and `browser/VisitedHistoryLogger` already own these records. | Phase 2 adds an explicit source table and DAO to this database, migration 32→33 if 32 remains current, unique canonical URL index and transactional order. Leave saved bookmarks and visits independent. Scope new reads/writes through the active profile's container. |
| Launcher and update identity | `app/src/main/AndroidManifest.xml` declares the Leanback entry point and app-ID-based provider authorities. `app/build.gradle.kts` enables the built-in updater for generic. `activity/main/AutoUpdateModel` reads `https://raw.githubusercontent.com/truefedex/tv-bro/master/latest_version.json` and generic APK URLs reference upstream releases. | In Phase 1 select a unique fork ID, label, icon and TV banner, preserve class namespaces/reflection, disable updater checks and installation entry points, and verify both manifest and outbound behavior on the fork APK. |

## First implementation files

Use `gradle/libs.versions.toml` and `app/build.gradle.kts` for the Phase 1 Compose additions. The baseline has no Compose compiler plugin or TV Material dependency. Resolve a compiler plugin compatible with the pinned Kotlin build, then demonstrate a single TV composable in the actual variant. Exercise `activity/main/MainActivity.kt`, `TvShell.kt` and `res/layout/activity_main.xml` at the host boundary. Keep the original WebView class name and provider keep rules when assigning the fork application ID. Manifest authorities already derive from applicationId. Test both launcher and external VIEW intents after the change.

For Phase 2 follow the schema exports under `app/schemas/` and extend `singleton/AppDatabase.kt` and `singleton/AppDatabaseMigrationTest.kt` in the corresponding main and test source sets. Connect the new DAO/repository in `AppContainer.kt`. A saved source can be pinned and favorited independently. Reject URL credentials and preserve query order, fragments, case-sensitive paths and non-default ports in canonical identity. Commit source metadata only after validation. On launch, recheck that the source is enabled and mark it opened only after navigation is accepted. History continues to record real visits.

## Discrepancies and priorities

1. **The design's browser interface is a proposal.** Upstream uses Android Views, ActiveModel and a tab controller. The spec's session port, playback capability model and feature ViewModels are new app boundaries. Preserve the existing session through a launcher round trip before moving controls into Compose.
2. **Source identity and protection use different scopes.** Distinct source URLs may share a host. Upstream stores one ad override per hostname and its public controller setter collapses a value equal to the global default into inheritance. Persist source intent separately, reconcile against the current host on explicit launch and use a single host-policy write path. Document same-host behavior and test changing the global default, redirects and returning to an existing tab. Never apply source exceptions to every embedded resource origin.
3. **Security defaults need a focused compatibility review.** The upstream WebView certificate warning can allow a user-confirmed exception. The CruizTV contract requires cancellation on TLS errors. Its URL entry must also reject credentials, unsafe schemes and malformed addresses. Audit the existing page bridges, permissions, URL logging, cleartext policy and unsolicited downloads before introducing CruizTV browser chrome. Use controlled positive and negative fixtures.
4. **The upstream default home and some network features do not fit a local, empty launcher.** Existing homepage bookmark suggestions, optional cloud-assisted Send to TV, search suggestions, partner settings and update checks have separate owners. Keep the fork launcher empty on first use and review exposed actions and requests during Phase 1 and Phase 3. Keep protection-list updates independently configurable.
5. **Screen images depict a capability-rich example.** Implement dashboard and library with local icons, real records, persistent visible focus and the design tokens. Use full width for browser and playback. Render status from actual state, omit unsupported controls, and treat later storyboard alternatives as reference only. Compare 720p/1080p screenshots using the standalone states and written contracts.
6. **Release traceability and licenses matter before distribution.** Source redistribution preserves the original copyright, conditions and disclaimer. Upstream's unmodified binary path applies to its own byte-identical releases. Modified distribution requires a distinct label without the upstream name, a different icon/application ID, and a GUI credit linking to upstream. Preserve third-party notices and audit the actually shipped filter lists/assets, including the Public Suffix List and HaGeZi blocklist terms. The proposed ID `com.cruizp.tv` awaits confirmation for delivery. [License](../LICENSE.md) · [Bundled notices](../app/src/main/assets/notices/app.json)

## Implementation sequence and review gates

| Phase | Proposed change | Evidence before proceeding |
| --- | --- | --- |
| 1 · Foundation | Add the compatible Compose compiler and TV Material through the catalog and app build. Place theme, focus primitives and launcher host under new feature packages in `:app`. Set fork identity and disable inherited app updates. | Open the inherited browser and return to the same launcher item. Compare focus/rail/empty-state at both sizes, test Back without Menu, inspect manifest and updater configuration. |
| 2 · Local sources | Add the Room migration, source entity/DAO, domain validation and repository, then Add/Edit, Manage and filtered Sources. Use HTTP(S), stable UUID, canonical URL uniqueness and explicit reorder actions. | Test duplicates including query/fragment semantics, overlapping writes, disabled rows, restart persistence, old-data migration and focus after edit/delete. |
| 3 · Home and Settings | Bind pinned, favorites, real upstream history and common preferences to the screens. Add quick actions, accessible empty states, scoped clearing and credits. | Verify one-OK launch, no fabricated rows, safe defaults, persistence and focus restoration on TCL. |
| 4 · Integrated browser | Wire toolbar, address entry, menu, progress, protection, error and immersive states to the existing session. Resolve host-policy and TLS differences above. | Exercise back/forward/stop, site settings, page-to-toolbar focus, allowed/blocked fixtures and authorized site playback. Verify the same tab survives a chrome toggle. |
| 5 · Fullscreen | Reuse the custom-view host and existing player decisions. Expose only actual capabilities and provide app-owned exit. | Test known VOD, non-seekable live and unsupported cases. Check focus, callbacks, one audio stream, media keys and Back. |
| 6 · Hardening | Add appropriate Compose instrumentation, screenshot, privacy, accessibility, network-loss and recreation checks. Measure a 30-minute session and repeated transitions. | Review all seven core screens and relevant overlay states, frame timing and memory trends. Record defects and outstanding hardware cases. |
| 7 · Delivery | Sign with the fork key, verify release/R8, attribution, versioned APK and checksum. Document install, upgrade and recovery. | Install the signed release beside upstream on the TCL, verify update and preserved data, and publish only within release authorization. |

Each phase gets its own change and documented review. The first implementation should prove the launcher ↔ existing page transition with focus restoration before widening the UI surface. Phase 0 establishes that baseline and leaves the fork's browser code intact.
