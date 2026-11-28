# CruizTV implementation log

## Phase 0 · Upstream baseline · 28 November 2026

**Outcome.** Selected upstream `6722f1c` and reproduced TV Bro 3.1.0 (86) from the identical CruizTV import tree. The generic WebView debug build, app tests, common tests and ad-block tests exited 0. JUnit reported 1,084 passing, four skipped and zero failed. The APK launched and rendered controlled local pages on a 1080p TCL and 720p Android TV emulator. A locally generated video advanced on both.

**Changes.** Added the baseline report, this phase log and four screenshots under `docs/baseline/`. Appended CruizTV-specific instructions to the existing root agent guide. Phase 0 used the original app source, resources and Gradle configuration.

**Review.** Compared architecture v1.0, both repository agent guides, all design specifications, screen sets and reference boards with the pinned source, build outputs and device evidence. Verified that Back reveals the upstream toolbar and that D-pad Right moves focus on TCL. The handoff's provisional branding, phase order, engine picker, sample counters and rich live controls require the resolutions documented in the baseline. The report also identifies concrete differences in host protection, certificate handling and the generic updater.

**Disposition.** The unmodified build and controlled device checks meet the architecture's technical baseline gate. The first emulator launch timed out and a subsequent cold launch succeeded. Streaming compatibility on owner-supplied sites, hand-operated remote behavior and prolonged playback are open. Phase 1 is the next implementation task. Start with the TV shell, focus restoration and distinct fork identity. Keep the existing tab and fullscreen owners.

[Commands, exact test results, source mapping, screenshots and seven-phase implementation plan](UPSTREAM_BASELINE.md)

## Phase 1 · TV launcher foundation

The main TV profile now opens on an empty Compose launcher with Open URL. The address dialog validates HTTP(S) input, preserves the submitted URL and warns on plain HTTP. The TV shell hosts Compose beside its existing browser view. Returning Home hides the browser and transfers focus without detaching the tab. Resume page reveals a live tab. After process death, Reopen last page asks the existing controller to restore the saved tab. The phone, incognito and kids profiles use their inherited interfaces.

**Browser and remote review.** The activity remains the sole browser event collector and Back dispatcher. While the launcher is visible the browser subtree cannot take focus and browser shortcuts yield to Compose. This fixed a TCL-only failure observed during review, where the inherited toolbar animation refocused the hidden WebView. In the browser, Back reveals the existing toolbar. At the start of history another Back returns Home. More → Home returns directly when history exists. The address IME and higher priority browser overlays retain their own Back handling.

**Build and identity.** The app uses the upstream Kotlin version for the Compose compiler, the 2026.11.01 Compose BOM and TV Material 1.1.0. The generic WebView debug APK keeps the upstream activity class under the distinct application ID `com.cruizp.tv.dev`. The launch intent resolves to the CruizTV label, new icon and 320×180 banner. Settings → About credits TV Bro and links to its source. The generated BuildConfig disables the built-in updater. The flag also guards manual checks and the download dialog. The release signing identity has a separate delivery gate.

Run the following from the repository root with the Android SDK available. The CI workflow runs the same checks on pushes and pull requests.

```sh
./gradlew :app:assembleGenericGeckoExcludedDebug :app:testGenericGeckoExcludedDebugUnitTest \
  :app:common:testDebugUnitTest :adblock:testDebugUnitTest :app:lintGenericGeckoExcludedDebug
```

Local verification used the wrapper with `--offline --max-workers=2` and JVM temporary files on the external volume. Assembly, tests and lint exited 0. App tests passed 918 with one skip, common passed 48, and adblock passed 120 with three skips. Lint on the untouched Phase 0 checkout reported 315 errors. The checked-in lint baseline contains only those inherited errors. On the Phase 1 tree, lint reported zero additional errors, 385 warnings and one hint. Debug APK SHA-256 for this local build was `0e023a3a610784c0437ab63b4f518fcd91ba76292e50286f3c8e18d2744f7cca`.

**Device checks.** On the 1080p TCL (API 31, WebView 157) and the 720p TV emulator (API 31, WebView 91), Open URL loaded the local fixture. D-pad/OK/Back restored the invoking control and resumed the original document with the entered text intact. The fixture distinguishes a main-document request from upstream’s separate favicon discovery request. One browser document load served the round trip. Input was injected with ADB on both devices. Hand-operated remote acceptance remains open. [TCL empty launcher](phase1/tcl-empty-launcher.png) · [720p launcher on return](phase1/emulator-return.png) · [TCL resumed document](phase1/tcl-resumed-page.png)

On the TV emulator, leaving the app and returning preserved the document marker and editable field. After a process stop, Home displayed Reopen last page and issued no fixture request until that action was selected. An external VIEW intent opened the fixture through the browser. The API 36 phone emulator displayed the inherited portrait browser and phone toolbar for the same external intent. The first phone launch during emulator boot timed out in the ADB timing command. The activity subsequently reached the foreground and displayed the fixture.

**Repeat the session check.** Run `python3 tools/launcher-fixture/server.py` on the host and `adb -s <serial> reverse tcp:45873 tcp:55910`. Install the debug APK, open the Leanback launcher, choose Open URL and submit `http://127.0.0.1:45873/`. Enter text, reveal the toolbar, return Home and select Resume page. Compare the document marker and field on screen. The fixture also reports the marker and field length when a key edits the page. Remove the test forwarding with `adb -s <serial> reverse --remove tcp:45873`. [Loopback fixture](../tools/launcher-fixture/server.py)

**TCL startup and return timing.** The debug APK took 7,659, 7,264, 7,371, 7,415 and 7,293 ms from a process-stopped Leanback launch to first Open URL focus. Median 7,371 ms, range 7,264–7,659 ms. Five warm returns from the same edited page took 221, 245, 222, 216 and 209 ms from the final Back key dispatch to launcher focus. Median 221 ms, range 209–245 ms. Device log timestamps mark the input and the Compose focus callback. These endpoints differ from Phase 0’s activity-display timing.

Warm re-entry met the 1-second target. Cold startup missed the 3-second target. In the instrumented debug launches, roughly 4.8 seconds elapsed between the activity selecting the main profile and Android reporting its first displayed frame. A separate TCL startup Perfetto trace was retained locally at `build/phase1/tcl-cold.pftrace` (SHA-256 `8bb5618d6c91cddc8251d57673c96a18cf376c3af67104542b93defff4ad2f58`). Profile the TV shell inflation and first Compose draw against a release-like build before changing engine initialization. Source persistence and the rest of Phase 2 have their own implementation gate.
