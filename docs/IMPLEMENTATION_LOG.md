# CruizTV implementation log

## Phase 0 · Upstream baseline · 28 November 2026

**Outcome.** Selected upstream `6722f1c` and reproduced TV Bro 3.1.0 (86) from the identical CruizTV import tree. The generic WebView debug build, app tests, common tests and ad-block tests exited 0. JUnit reported 1,084 passing, four skipped and zero failed. The APK launched and rendered controlled local pages on a 1080p TCL and 720p Android TV emulator. A locally generated video advanced on both.

**Changes.** Added the baseline report, this phase log and four screenshots under `docs/baseline/`. Appended CruizTV-specific instructions to the existing root agent guide. Phase 0 used the original app source, resources and Gradle configuration.

**Review.** Compared architecture v1.0, both repository agent guides, all design specifications, screen sets and reference boards with the pinned source, build outputs and device evidence. Verified that Back reveals the upstream toolbar and that D-pad Right moves focus on TCL. The handoff's provisional branding, phase order, engine picker, sample counters and rich live controls require the resolutions documented in the baseline. The report also identifies concrete differences in host protection, certificate handling and the generic updater.

**Disposition.** The unmodified build and controlled device checks meet the architecture's technical baseline gate. The first emulator launch timed out and a subsequent cold launch succeeded. Streaming compatibility on owner-supplied sites, hand-operated remote behavior and prolonged playback are open. Phase 1 is the next implementation task. Start with the TV shell, focus restoration and distinct fork identity. Keep the existing tab and fullscreen owners.

[Commands, exact test results, source mapping, screenshots and seven-phase implementation plan](UPSTREAM_BASELINE.md)
