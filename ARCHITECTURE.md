# CruizTV — Product & Software Architecture

**Version:** 1.1 · MVP engineering specification  
**Status:** Phase 0 verified. Phase 1 implemented on 28 November 2026. See the [phase review](docs/IMPLEMENTATION_LOG.md#phase-1--tv-launcher-foundation).\
**Target:** TCL Smart TV Pro (G08), Android 12 / API 31  
**Stack:** Kotlin, Jetpack Compose for TV, Android Jetpack, TV Bro fork  
**Working product name:** CruizTV (previous design references use StreamNest)  
**Fork:** `pekmah/cruiztv` · **Proposed application ID:** `com.cruizp.tv`  
**Audience:** Codex and other implementation agents, developer, reviewer

> Build a fast, remote-first launcher for the user's own saved streaming websites, with a reliable embedded browser, protection from intrusive ads and pop-ups, and a distraction-free video experience. Preserve TV Bro's browser internals; replace or augment its presentation incrementally. No backend is required.

## 1. How to use this specification

The architecture and phase plan live in this file. The supplied StreamNest handoff under `docs/design/` provides the screen references. Use CruizTV for visible branding and retain the approved layouts. The release name and package still require confirmation.

Read the existing upstream `AGENTS.md`, `CLAUDE.md` if present, license, and build configuration before editing. Preserve upstream instructions relevant to inherited code. Merge project-specific instructions into root `AGENTS.md` without discarding inherited constraints. Read the design handoff's `AGENTS.md`, `README.md`, and all of `06-specs/`.

**Order of authority:** actual pinned upstream capabilities and license/security constraints → this architecture and explicit user requirements → handoff text specifications → standalone screen images → older storyboard/alternative imagery. If a design depicts unavailable functionality, implement the capability-safe alternative in this file, and report the discrepancy. Do not invent APIs, screen content, measurements or a successful test.

## 2. Product scope and principles

### 2.1 MVP requirements

| ID | Requirement | Done when |
|---|---|---|
| F01 | Home dashboard | One OK press opens a saved, enabled source; pinned sources, real recent visits and quick actions are accessible. |
| F02 | Source library | Add/edit/delete, search, filter, pin, favorite, enable/disable and reorder locally. |
| F03 | Browser | Open HTTP(S) pages within the app; back/forward, reload/stop, Home, URL entry, menu, immersive mode and remote cursor work. |
| F04 | Protection | Reuse upstream ad and popup filtering; accurate global/site status; safe navigation and a usable per-site fallback. |
| F05 | Video | Enter and exit website fullscreen without destroying the session; supported player controls and reliable Back. |
| F06 | Live viewing | Adapt controls to actual live/seekable capabilities, with a native website-player fallback. |
| F07 | Settings | Real browser/protection/input/privacy preferences, data clearing, startup behavior, app info and upstream credits. |
| F08 | TV delivery | Signed APK, unique identity, landscape layout, launcher banner, keyboard and physical remote usability. |

Supported categories: Movies, Sports, Series, Live TV, Other. They classify websites, not individual media items. Favorites and pinned items are independent flags. The library is empty on a clean production install; the user adds their own sites. The app does not host, proxy, scrape or catalogue media. Only use sources and streams the user is authorized to access.

### 2.2 Explicitly out of scope

Backend/API, authentication/accounts, analytics, cloud synchronization, mobile companion app, external movie databases, recommendations, schedules, automatic source discovery, IPTV/M3U catalogues, automated failover, scraping or extraction of protected streams, DRM or access-control circumvention, universal watch progress, custom multi-tab manager, subscription/payment system and runtime switching between browser engines. Preserve compatible upstream functions when necessary, but do not expose additional complex navigation for them in the MVP. No custom OTA updater. A dedicated Media3 player for authorized direct URLs is a later decision unless the pinned upstream already offers a safe compatible player path that can be retained.

### 2.3 Engineering priorities

1. Playback compatibility and session stability over visual embellishment.
2. D-pad focus and predictable Back over touch-oriented interaction.
3. Reuse over rewrite; small reviewable changes rather than premature Gradle modularization.
4. State-driven UI; every action functional, appropriately disabled/hidden or explicitly an informational label.
5. Local-first privacy and reliable persistence; no secret collection or telemetry.

## 3. Upstream baseline and architecture decisions

Phase 0 built the unmodified fork import `3e955b4b`. Its tree matches upstream `6722f1c3`, the revision used for TV Bro 3.1.0 (86). Use the full commit recorded in the baseline when reproducing that build. The public `v3.1.0` tag resolves to a different tree. The selected variant is `genericGeckoExcludedDebug`. It passed 1,084 tests with four skips and played the controlled H.264 clip on the TCL and the emulator. [Build, tests and device evidence](docs/UPSTREAM_BASELINE.md)

The verified modules are `:app`, `:app:common`, `:adblock` and the optional `:app:gecko`. Each APK registers one engine. Keep the TV shell integration inside `:app` and retain the existing engine, cursor, tabs and fullscreen host.

| Decision | Architecture choice | Rationale / constraint |
|---|---|---|
| ADR-01 | Fork TV Bro, pin a tested release/commit | Avoid implementing web rendering, cursor dispatch, history and fullscreen from scratch. Prefer a supported stable baseline; evaluate a prerelease only if its improvements are needed and regression tests justify it. |
| ADR-02 | Start with system WebView build | Smaller dependency footprint; actual site playback must be measured. Gecko is a separate build candidate, not a Settings switch. |
| ADR-03 | Incremental Compose adoption | Compose for new launcher, menus, dialogs and browser chrome; Android Views/Fragments or existing host for inherited engine and fullscreen surface. |
| ADR-04 | Feature packages inside `:app` | Keep existing Gradle graph and avoid unnecessary new modules for the small MVP. Extract pure logic only if clear boundaries justify it. |
| ADR-05 | MVVM + unidirectional data flow (UDF) | ViewModels expose immutable state; commands flow to repositories/controllers; use case classes only for shared nontrivial rules. |
| ADR-06 | Existing Room + preferences | Add source tables and safe migrations; retain upstream history, cookies, bookmarks, engine preferences and blocker stores. No parallel browser DB. |
| ADR-07 | Capability-driven player | Site or upstream owns media session; app owns container/navigation. No fabricated timelines, quality lists or episode metadata. |
| ADR-08 | Manual dependency injection | Use the existing AppContainer to supply profile-scoped repositories. MainActivity binds its browser adapter. Pass dependencies to feature ViewModels through their factories. |
| ADR-09 | Local signed sideload | No service/backend; turn off inherited upstream auto-update and unrelated external configuration for the fork. Keep user-controlled browser engine and protection updates only where safe and appropriate. |

### 3.1 Baseline record and upstream changes

The Phase 0 record covers the following items. When changing the upstream pin or selected engine, update the affected evidence before building features against it.

- Git remote, tag and exact SHA, license, module graph, existing agent instructions, Kotlin/AGP/Gradle/JDK/SDK versions, supported ABI and actual minimum OS.
- Actual file/symbol mapping for engine interface/factory, browser/tab/session ownership, fullscreen callback host, cursor dispatch, key bindings, popup/adblock, native/embedded playback, Room schema/DAOs, preference store, history/bookmarks, launcher manifest and auto-update URLs.
- Build variant selection, exact commands, clean build results, unit test results and any failures reproduced unmodified. Inspect Gradle tasks; do not guess task names.
- TCL model, OS/API level, ABI, display metrics, available RAM/remote keys, system WebView provider/version, and playback test results with user-authorized sample URLs. If hardware or sites are missing, mark as pending; test with emulator and controlled test content first.
- Risk assessment for migrating the shell; note which engine/player controls and site override options actually exist. Compare a Gecko build only if WebView does not satisfy compatibility tests.

Use JDK 21 for Gradle and the wrapper, variant and test commands recorded in the baseline. The generic flavor enables the upstream APK updater. Disable its checks and installation entry points in Phase 1.

## 4. Technology stack

| Layer | Technology / approach |
|---|---|
| Language | Kotlin, Kotlin DSL, Java only for inherited interop if needed |
| Build | Existing Gradle wrapper, Android Gradle Plugin, `gradle/libs.versions.toml`, upstream convention plugins |
| TV UI | Jetpack Compose Foundation, `androidx.tv:tv-material`, UI tooling/previews; one consistent TV Material theme |
| Android interop | `AndroidView` / `ComposeView` or existing Activity/Fragment host, AndroidX WebKit for WebView integration where needed |
| State/lifecycle | AndroidX Lifecycle, ViewModel, SavedStateHandle, Kotlin coroutines, Flow/StateFlow, lifecycle-aware collection |
| Navigation | Small typed launcher route stack in the TV shell. MainActivity retains browser and Back dispatch. |
| Storage | Existing Room DB and KSP/codegen, migrations and DAO flows; upstream preferences plus app-only preferences as necessary |
| Rendering | Existing `WebEngine` abstraction, WebView-first variant, optional separately compiled Gecko variant |
| Protection | Existing upstream blocker/filter engine, popup policy and engine delegates |
| Playback | Existing fullscreen host and site/upstream media session, capability adapter; no new native playback dependency required for MVP |
| Testing | Existing JUnit/Robolectric/Room migration tests, kotlinx-coroutines-test, Compose UI instrumentation, Android TV emulator and physical TCL |
| Build/release | Gradle lint, debug/release APK, Android SDK platform-tools/ADB, local or GitHub Actions CI |

Do not pin guessed dependency versions in a new build file. Use the selected upstream catalog as baseline, add only compatible Compose/Lifecycle/test artifacts, validate Kotlin Compose compiler compatibility, and lock dependencies to reviewed versions. Do not introduce Flutter, React Native, JavaScript frameworks, server-side rendering, Redux or a backend.

## 5. System architecture and dependency boundaries

```mermaid
flowchart TD
    R[TV remote / Android IME] --> I[Input and Back coordinator]
    I --> U[Compose for TV UI]
    I --> H[Browser / fullscreen host]
    U --> V[Feature ViewModels]
    V --> D[Source and preferences repositories]
    D --> DB[(Existing Room DB)]
    D --> P[(Upstream / app preferences)]
    V --> B[Browser session port]
    V --> C[Playback capability port]
    B --> A[TV Bro integration adapters]
    C --> A
    H --> A
    A --> T[Upstream browser core / tabs]
    T --> E[Registered WebEngine]
    T --> F[Existing adblock and popup protection]
    E --> W[Website / authorized media player]
    W --> E
    E --> A
    A --> V
    T --> DB
```

The only required external network connection is from the embedded browser to user-selected websites and legitimate resource/filter providers. There is no CruizTV cloud service. The TV's Android system owns networking, IME, volume and launcher behavior. Browser sessions, DOM, media buffers and cookies are owned by the inherited engine. Compose renders state and issues commands; it does not become a browser engine.

### 5.1 Layering rules

- `ui`/`feature`: composables, UI models, ViewModels, navigation, focus; no SQL, engine-specific casts, raw browser client creation or networking.
- `domain`: source models, validated URL identity and ordering, repository ports and pure use cases. No Android View, Room annotations or Compose types.
- `data`: entities/DAO, migrations, preference access, repository implementations, mapping; expose domain types and flows.
- `integration.tvbro`: boundary between feature contracts and real inherited controllers, callbacks, state, settings and player. Engine-specific code stays with its existing engine module. Keep app/common free of Gecko-specific compile-time dependencies.
- `app` composition root: dependency wiring, lifecycle and manifest; use one owner for each mutable resource. Feature packages must not directly depend on each other's internal ViewModels.

### 5.2 Proposed package layout

Adapt the base package to the real upstream project. New code can live under `com.cruizp.tv` even if inherited code retains its namespace; avoid global package renaming until reflection, manifests, R8 and engine registration are understood. Gradle application ID is distinct from namespace.

```text
cruiztv/
├── AGENTS.md
├── ARCHITECTURE.md
├── docs/
│   ├── design/                    # supplied visual handoff and specifications
│   ├── UPSTREAM_BASELINE.md        # Phase 0 evidence
│   ├── IMPLEMENTATION_LOG.md      # per-phase changes, tests, screenshots, decisions
│   └── RELEASE.md                 # actual build/install/update/rollback instructions
├── gradle/libs.versions.toml
├── app/
│   ├── common/                    # inherited :app:common — shared engine contracts
│   ├── gecko/                     # inherited :app:gecko — optional engine
│   └── src/main/java/com/cruizp/tv/
│       ├── app/                   # app container, host wiring, navigation root
│       ├── ui/
│       │   ├── theme/             # palette, typography, shape, spacing
│       │   ├── components/        # focusable TV cards, rail, action chips, dialogs
│       │   └── navigation/        # destinations, Back, focus restoration
│       ├── domain/
│       │   ├── model/
│       │   ├── repository/
│       │   └── policy/            # URL identity and source ordering
│       ├── data/
│       │   ├── local/             # additions to existing DB/DAO and preference bridge
│       │   ├── mapper/
│       │   └── repository/
│       ├── integration/tvbro/     # engine, session, input, protection, playback adapters
│       └── feature/
│           ├── home/
│           ├── sources/           # browse, manage, edit and shared source components
│           ├── browser/          # chrome, menu, UI state and View host integration
│           ├── playback/         # fullscreen chrome and capability-aware overlay
│           └── settings/
├── adblock/                       # inherited filtering module; do not replace
└── buildSrc/                      # inherited conventions
```

Paths are proposed for new files, not asserted upstream paths. Use `src/test` and `src/androidTest` in the owning module. Keep engine-only classes out of feature code; do not create an independent browser tab system.

## 6. Source library and persistence

### 6.1 Data ownership

Add the source entity and DAO to the existing Room `AppDatabase` (schema 32 at the pin). Wire the repository through the active profile’s `AppContainer.data`. Main and kids each use their own database. Respect the inherited profile restrictions and keep incognito visits out of recents. Creating or deleting a source changes only source metadata. Save Page uses the editor’s validation and duplicate handling. Existing bookmarks and history retain their own repositories.

| Source field | Proposed type / rule |
|---|---|
| `id` | UUID string, immutable; generated once |
| `name` | Nonblank, trimmed, max 80 characters |
| `url` | User-entered validated HTTP(S) URL with sensitive components preserved in private storage |
| `urlKey` | Deterministic canonical identity, unique index |
| `category` | MOVIES / SPORTS / SERIES / LIVE_TV / OTHER; stable persisted string |
| `iconKey` | Local allowlisted icon token; category fallback; no remote image requirement |
| `enabled` | Boolean, default true |
| `pinned` | Boolean, default false |
| `favorite` | Boolean, default false |
| `sortOrder` | Integer, global ordering, tie-break on id |
| `createdAt`, `updatedAt` | UTC epoch milliseconds |
| `lastOpenedAt` | Nullable UTC epoch milliseconds; set only after a real launch is accepted by the session |

Unique key: parse URL using an appropriate URI parser; require valid host; normalize scheme and host to lowercase, omit default port, use `/` for empty path; preserve path case, query order/encoding, fragment and non-default ports. Reject credentials in URL userinfo and invalid/control characters. Treat different paths, fragments and queries as distinct (single-page applications may depend on them). Prefer HTTPS for new sources; allow HTTP only under an explicitly designed, tested cleartext policy with warning, otherwise explain why a URL cannot open. Never silently downgrade HTTPS. Do not broadly enable file, content, intent or javascript schemes as source URLs. Keep full URLs private; redact sensitive queries in logs/UI summaries. No aggressive tracking parameter rewriting.

Queries: enabled-only Home/Sources/Favorites; Manage includes disabled; search name, URL host and category case-insensitively; `sortOrder ASC, id ASC`; Recent visits use upstream history (display real page title when known, domain and timestamp; no invented thumbnail or watch-progress). Group or limit recent dashboard entries (e.g. latest six distinct eligible URLs) without altering upstream history. A source deletion removes only source metadata, not history/cookies or other bookmarks. Disabled sources cannot be launched from source cards; ordinary history navigation is independent of saved source enablement. Pin and favorite may remain stored while disabled and reappear when enabled. Reorder in a transaction with stable IDs; preserve deterministic ordering when filtering. On insert choose next order; on delete close gaps if necessary. Export Room schemas, increment DB version and test migration from the actual supported previous versions; never destructive fallback on release.

### 6.2 Repository contracts (illustrative Kotlin)

Names below are new app contracts, not upstream APIs; adjust after preflight. Use typed validation errors and repository results; expose exceptions only at a controlled boundary.

```kotlin
enum class Category { MOVIES, SPORTS, SERIES, LIVE_TV, OTHER }

data class SourceDraft(
    val name: String,
    val url: String,
    val category: Category,
    val iconKey: String,
    val pinned: Boolean = false,
    val favorite: Boolean = false
)

interface SourceRepository {
    fun observeSources(): Flow<List<StreamingSource>>
    suspend fun get(id: String): StreamingSource?
    suspend fun create(draft: SourceDraft): SourceWriteResult
    suspend fun update(id: String, draft: SourceDraft): SourceWriteResult
    suspend fun setEnabled(id: String, enabled: Boolean)
    suspend fun setPinned(id: String, pinned: Boolean)
    suspend fun setFavorite(id: String, favorite: Boolean)
    suspend fun move(id: String, direction: MoveDirection)
    suspend fun delete(id: String)
    suspend fun markOpened(id: String, openedAtMillis: Long)
}
```

`StreamingSource` mirrors the domain fields above; `SourceWriteResult` is a sealed success/validation/duplicate/storage-failure result. Upstream history repository exposes actual visited-page summaries via adapter. Prefer transactions for mutations, a unique DB constraint to enforce identity even under concurrent saves, background database operations and reactive observation. Avoid separate mutable copies of persisted lists in each screen.

### 6.3 Preferences

Reuse upstream settings/`Config` rather than introducing conflicting toggles. Use the existing store for engine/protection/remote settings; persist app-only options in the same supported abstraction or DataStore if there is a clean need. Do not create a mirror value for a setting that the engine already owns.

| Preference | Default / behavior |
|---|---|
| Global ad filtering | On if upstream supports it |
| Global popup protection | On when supported. Retain the upstream popup policy independently of ad filtering. |
| Site protection | Current hostname’s stored override, falling back to the global setting (§10) |
| Cursor sensitivity/mode | Existing safe default; persist selection when supported |
| Startup | Home dashboard; optional last session only if upstream can restore it safely |
| Browser UA / zoom | Upstream defaults, changed only through supported actions |
| Restore session | Preserve within active app; after restart follow explicit preference and validated engine restoration |
| Engine | Read-only current build label, no runtime selector |
| Privacy | Clear browsing data by explicit scope; keep saved sources unless separately requested |

## 7. Screen and navigation architecture

All screens use the design handoff under `docs/design/01-screens/`. A route is a conceptual destination; reuse upstream host/activities instead of forcing a rewrite. There must be exactly one browser session owner and one navigation authority coordinating launcher, engine and overlays.

| Screen / route | UI and actions | State owner |
|---|---|---|
| Home `home` | Rail, search/URL, real protection status, pinned, categories, recent, quick add/manage/settings/open. Empty state with Add Source. A live tab can be resumed from Home. | HomeViewModel + repositories |
| Sources `sources(filter)` | Enabled cards, category chips/search, favorite filter, open, options, manage/add. Empty and no-results states. Sports/Movies/Series/Live TV reuse this route with filter. | SourcesViewModel |
| Manage `sources/manage` | All rows incl. disabled, add, edit, enable, pin, favorite, explicit move up/down, delete confirmation; no drag-only interaction. | ManageSourcesViewModel |
| Add/Edit `sources/edit(id?)` | Name/URL/category/icon, pin/favorite, read-only site protection for a valid host (§10); validation, native TV keyboard, save/cancel, dirty discard. | SourceEditorViewModel |
| Browser `browser(sourceId?)` | Full-width web content, hideable toolbar, loading/error/protection, overflow, native cursor/direct mode. No fixed rail. | BrowserViewModel + session host |
| Video `fullscreen` | Host presentation state within browser, no new URL/session. Controls hidden/revealed; live/VOD and native fallback. | PlaybackViewModel + fullscreen host |
| Settings `settings(section)` | Browser, Ad Protection, Input/Controls, Privacy/Data, Homepage, About. Show only supported settings. | SettingsViewModel |
| History `sources(history)` | Reuse listing shell with actual visit rows; open/clear, not source cards with fabricated metadata. | History adapter / SourcesViewModel |

Rail: Home, Sources, Sports, Movies, Series, Live TV, Favorites, History, Settings. Root Back delegates to Android; Home explicitly returns to dashboard. Never add the fullscreen video state as a second browser instance or navigate away from the underlying page to show controls.

### 7.1 Main flows

```mermaid
flowchart LR
    Home --> Sources
    Home --> Browser
    Sources --> Manage
    Manage --> Edit[Add / Edit]
    Edit -->|save or cancel| Manage
    Sources -->|open| Browser
    Browser -->|site fullscreen| Video
    Video -->|exit fullscreen| Browser
    Browser -->|Home / back after history| Return[Restore origin route or Home]
    Home --> Settings
```

Launch source: `OK → validate current enabled source → set origin route/focus anchor → request navigation through existing session → browser loads target → actual engine events update title, URL, loading, protection → show page or error`. Duplicate OK events must not launch twice. If no active session, initialize using inherited flow; if one exists, use policy for switching sources and confirm when interruption would stop active playback. Browser Back follows engine history, then returns to original launcher screen. Explicit Home returns to Home. Never discard the previously focused card unnecessarily.

Add/edit: draft state is independent of database until Save. Validate, keep form/error visible on failed save, confirm discard when dirty, navigate only after a successful write. Manage updates reactive data. Deletion defaults focus to Cancel. Reorder via accessible row options, not gesture-only handles. Use shared empty state, error, loading and confirmation components.

## 8. State and lifecycle contracts

Use immutable screen `UiState` from ViewModels and `collectAsStateWithLifecycle`. Composables receive state and actions; do not start DB operations or open URLs during recomposition. `SavedStateHandle` holds lightweight route/draft/search/focus identifiers; engine views, controllers and contexts are not serialized or stored in a ViewModel. Use lifecycle-scoped host callbacks, main-thread engine access where required, `viewModelScope` for UI state, IO for storage/filter compilation, and structured concurrency. Cancel stale jobs on navigation. Present one-shot work (navigation/dialogs) through explicit consumption or state transitions so rotation/recomposition cannot repeat commands.

```text
UserAction -> ViewModel / coordinator -> repository or browser port
           -> mutation / callback -> authoritative state -> UI render
```

Distinguish four concerns: persisted app/source data, browser session state, fullscreen/playback state, transient UI layers. Source editor, selected chip, focused ID and overlays do not own engine state. Use stable source IDs as list keys. Save the launcher route and focus key within the active profile. Upstream’s `CurrentTabState.tabIdentity` is a process-local object identity. Discard it on recreation and let the controller restore its own persisted tabs. Drop pending actions and focus anchors when switching browser spaces. Focus restoration checks whether the previous target still exists, then selects the nearest enabled neighbor or Add Source. Do not hide controls while a modal, keyboard, or actively focused playback slider/menu is being used.

Browser conceptual states:

```text
Session: Absent -> Creating -> Ready -> Closing -> Absent
Page:    Idle -> Loading(navId) -> Loaded | Stopped | Error
Mode:    ToolbarVisible <-> ImmersiveBrowser <-> (via host callback) FullscreenVideo
Layer:   None | AddressIME | Menu | SiteProtection | Confirm | Error | PlayerOptions
Focus:   Launcher | BrowserChrome | WebContent | VideoControls | NativePlayer | Modal
```

Mode and overlay are separate. Immersive web browsing does not mean video fullscreen. All page state is keyed by active tab/session and navigation generation where necessary so late callbacks from previous loads cannot replace current URL/progress/error. Browser rendering is lifecycle-aware: one active view/host attachment, no recreate on chrome toggle, no `loadUrl` on every Compose update; detach listeners on disposal and release the actual engine only via its owner. On process death use upstream saved state if supported; otherwise restore launcher and clearly reload a saved source on explicit request. Avoid silently starting playback after reboot/recreation.

## 9. Browser subsystem

### 9.1 Integration design

Mount a `ComposeView` in the TV shell. `MainActivity` keeps the existing tab container, fullscreen callbacks and the sole collector of `BrowserController.uiEvents`. That stream delivers each event to one consumer. Forward UI-relevant events from the existing collector and derive persistent chrome state from `currentTabState`. Compose sends explicit commands to an activity-scoped adapter. `BrowserController` owns the tabs and their engine lifecycle. The phone shell continues through its inherited entry point. [Activity host](app/src/main/java/com/phlox/tvwebbrowser/activity/main/MainActivity.kt) · [Browser controller](app/src/main/java/com/phlox/tvwebbrowser/browser/BrowserController.kt)

```kotlin
// Proposed app-facing API; no assertion that upstream exposes these exact methods.
interface BrowserSessionPort {
    val state: StateFlow<BrowserUiState>
    fun dispatch(action: BrowserAction)
}

sealed interface BrowserAction {
    data class Open(val url: String, val sourceId: String?) : BrowserAction
    data object Back : BrowserAction
    data object Forward : BrowserAction
    data object Reload : BrowserAction
    data object Stop : BrowserAction
    data object ToggleChrome : BrowserAction
    data object ExitFullscreen : BrowserAction
    data object ToggleCursorMode : BrowserAction
}
```

`BrowserUiState` should expose active session ID, source ID if known, current display URL/title, back/forward availability, loading/progress (nullable determinate progress), typed main-frame error, actual protection state and optional blocked-event counts, cursor capability/mode, supported page actions and fullscreen state. Do not report success until engine callbacks confirm meaningful state. Coalesce progress updates to avoid unnecessary recomposition. A separate coordinator resolves app Home/Back/modal navigation; no fake web navigation in the UI.

### 9.2 Browser actions

Primary toolbar (left to right, adapt spacing): Back, Forward, Refresh/Stop, Home, address field, Save/Bookmark, Protection, Cursor, Immersive, More. A focused label or accessible description clarifies each icon. When screen width is constrained, move secondary actions to More; core navigation stays easy to reach. No permanent rail on website screens. Use `02-browser/` designs and `06-specs/action-matrix.md` as references.

| Action | Implementation and acceptance rule |
|---|---|
| Back | Close upper UI layer first; use actual engine history; at its start, return to origin route. One physical key press produces one navigation. |
| Forward | Enabled only when actual forward navigation is possible. |
| Refresh | Reload current page through existing engine; keep cookies/session. |
| Stop | Replaces Refresh during loading; cancels pending load; returns to normal toolbar state. |
| Home | Return to CruizTV dashboard; confirm when leaving active playback would interrupt it. Do not silently leave audio playing. |
| Address/Open URL | Editable field with Android TV IME; validate HTTP(S), submit once. Search saved sources on launcher; website address entry is separate and must not silently turn a typo into a third-party search. |
| Save page | Offer prefilled Add Source, or edit existing matching source; preserve upstream bookmark functionality if accessible. |
| Cursor/direct navigation | Switch through inherited input interface if supported, not simulated touch by Compose. Persist supported preference. |
| Immersive | Hide app chrome, keep web session; visible/capability-tested way to bring toolbar back and exit. |
| More | Open focusable action list, works without a dedicated physical Menu key; Back restores invoker. |
| Find | Reuse upstream implementation if present; only report real match counts. |
| Zoom in/out/reset | Only if supported by the active engine; meaningful bounds and reset. |
| Desktop/mobile site | Reuse supported viewport/user-agent mechanism; reload only if needed. |
| History | Read upstream visits, open entries, clear with confirmation. |
| Page info | Show actual top-level origin, security and permission information; do not imply all content is trusted. |
| Site protection | Inherit/On/Off if supported, current actual state, explain reload requirement. |
| Clear site data | Only expose when engine supports correct scope; confirm that sessions may sign out. |
| Downloads | Keep legitimate upstream user-initiated downloads if compatible; block unsolicited APK/download launches. No new download manager required. |

All unavailable secondary actions must be omitted or disabled with an explanation. Preserve browser history across chrome toggles; loading progress is indeterminate if the engine has no percentage. Treat main-frame errors differently from failing images/ads; a blocked subresource is not a page failure. Provide Retry and Home for recoverable network errors. TLS warnings, malformed URLs and unsafe external intents must fail safely; do not retry through insecure alternatives.

### 9.3 Navigation and input ownership

The web-content host is focusable and retains the upstream D-pad/virtual cursor handling. Launcher, toolbar and menus use Compose focus. Make transfers between chrome and content explicit. Suggested fallback if the physical remote lacks Menu: preserve an always-reachable toolbar reveal affordance (or a documented, nonconflicting upstream-supported key gesture) and Back to reveal chrome while immersive; test a basic remote with only arrows/OK/Back. Do not rely on a physical Menu, mouse, touchscreen, or arbitrary long-press alone. Do not globally intercept media/volume keys. Native IME/modal/player focus has precedence over browser cursor. Use the chosen upstream key map; expose the actual mapping in Remote Guide.

## 10. Protection and security

Use the existing blocker engine and popup delegates. Do not implement a second regex-based ad blocker or a proxy server. The upstream current repository has a dedicated `:adblock` module; keep filter compilation/caching and tests in its existing boundaries. Inspect supported list sources, license, update schedule, exception model, and per-engine limits. Reuse verified policies rather than promising every advertising format will be removed.

**Site protection on the pinned build.** The blocker reads the hostname’s stored override and falls back to the global setting. Request and cosmetic-filter callbacks receive page URLs and have no saved-source or tab identifier. Two sources on the same hostname therefore share one rule, including when open in different tabs. Opening, editing or deleting a source must leave the host policy untouched. [Blocker implementation](app/src/main/java/com/phlox/tvwebbrowser/browser/adblock/AppEngineAdBlocker.kt)

The handoff shows a source-level selector. On this build, show the effective rule and hostname in the editor, and offer changes in the browser’s **Site protection** dialog. Label changes as applying to all pages on that hostname. The upstream setter reloads the active tab and clears the host override when the selected value equals the global default. Display the resulting inherited status. If the filter engine is unavailable, show that status separately from the saved preference. After a redirect, read the destination host’s policy. Popup settings and certificate checks retain their own rules. [Host policy and setter](app/src/main/java/com/phlox/tvwebbrowser/browser/BrowserController.kt)

| Requirement | Rule |
|---|---|
| Network filtering | Reuse engine integration; know that not all requests/redirects/service workers/media paths are observable. For WebView, `shouldInterceptRequest` runs off UI thread and does not cover all schemes/redirect hops. |
| Popup and redirect safety | Use existing window/popup policy and navigation checks. Allow only justified user-initiated web windows per policy; prevent automatic external app/download launches. Do not block every cross-domain resource; legitimate players/CDNs may require them. |
| Cosmetic filters | Only if already supported by the chosen filtering engine. Avoid blind DOM mutation or injecting arbitrary scripts into third-party pages. |
| Counters | Display actual event counts only if the engine provides reliable events; otherwise simply show protection enabled/disabled/unavailable. Counts mean blocked requests/events, not guaranteed ads. Rate-limit toasts. |
| Filter updates | Keep a last-known-good ruleset on failure, use authenticated HTTPS sources and existing validation/caching; no UI-thread compilation. Do not introduce a custom automatic APK update channel. |
| Permissions | Deny unknown/unrequested camera, mic, geolocation, file access and downloads by default. If legitimate user-requested permission is supported, show origin and scope and use normal Android permission flow. |
| TLS / browsing | Never ignore certificate errors, enable blanket mixed content or disable Safe Browsing where supported. Restrict dangerous URI schemes and unnecessary WebView file access. Preserve ordinary website login/cookies. |
| JS bridge | No app-wide unrestricted `addJavascriptInterface` for untrusted web pages; do not expose filesystem, secrets, signing tokens or privileged native operations to page content. Use reviewed origin-scoped upstream mechanisms only when necessary. |
| Privacy | No telemetry, remote logs or secret sync. Do not log full URLs, query tokens, cookies, form content or credentials. Debugging disabled in release. Keep source URLs, history, sessions and profile data local. Disable cloud backup for the fork and exclude this data from device transfer. Check the merged manifest and both backup rule formats before source persistence ships. The pinned rules exclude only two preference files. |

Test filtering using controlled pages with known permitted/blocked resources and popup events, and user-authorized streaming sites. A setting must reflect effective behavior, not just update a preference UI. If a page breaks, allow a scoped, explicit policy adjustment and retry; never silently weaken global protections. Do not bypass access controls, DRM or platform entitlement checks.

## 11. Fullscreen and playback architecture

### 11.1 Ownership and host lifecycle

There are two supported presentation paths: website-native fullscreen through the engine and, only if already present and compatible, upstream embedded playback for authorized media. The MVP does not extract streams or implement a general-purpose replacement video player. The app owns navigation, outer chrome, overlay focus and the fallback exit; the engine or actual player owns media state, audio/video rendering, seek and tracks.

For Android WebView, the host must honor the inherited `WebChromeClient.onShowCustomView` / `onHideCustomView` pair and associated custom-view callback; attach the fullscreen view exactly once, hide launcher/browser chrome, and restore the prior view and focus on exit. Avoid double invocation or duplicate audio. Gecko follows its own delegate contract; do not apply WebView-specific callbacks to it. Use the inherited surface/player hierarchy and lifecycle rather than injecting a duplicate media element. Fullscreen events may be initiated by the website itself. Preserve underlying navigation state. Keep the screen awake for actual active fullscreen playback (or inherited fullscreen policy if playback state is unavailable), release the keep-awake flag when leaving foreground/fullscreen. Do not create background audio/playback service for MVP; ensure exit/background behavior follows documented, tested inherited lifecycle. If media cannot be paused by an API, use the existing lifecycle stop/release path when explicitly leaving; confirm interruptions when needed.

```mermaid
sequenceDiagram
    participant Site as Website / player
    participant Engine as Upstream engine
    participant Host as Fullscreen host
    participant UI as Compose overlay
    Site->>Engine: Fullscreen request
    Engine->>Host: Native fullscreen callback
    Host->>Host: Attach fullscreen surface; hide browser chrome
    Host->>UI: Fullscreen state + supported capabilities
    UI->>Host: Exit fullscreen (Back/action)
    Host->>Engine: Request supported exit once
    Engine->>Host: Exit callback
    Host->>Host: Restore previous page view and focus
```

### 11.2 Capability contract

Use capability values derived from an actual exposed upstream media/session API. Distinguish `unknown`, `unsupported`, and `supported`; unknown is not supported for rendering actionable controls. Use nullable position, duration and live-window metadata. Values are real and updated only when reliable. Do not access arbitrary cross-origin iframes, guess playback URLs, override player restrictions, or inject scripts to defeat an intended access mechanism.

```kotlin
// Conceptual, app-owned model; adapt to the actual player boundary.
enum class Availability { UNKNOWN, UNSUPPORTED, SUPPORTED }
enum class StreamKind { UNKNOWN, ON_DEMAND, LIVE }
data class PlaybackCapabilities(
    val playPause: Availability,
    val seek: Availability,
    val liveEdge: Availability,
    val quality: Availability,
    val captions: Availability,
    val audioTracks: Availability,
    val playbackRate: Availability,
    val episodeNavigation: Availability,
    val aspectMode: Availability,
    val mute: Availability
)
```

Expose current playing/buffering state, optional position/duration/seekable interval, real track/options lists and selected values only when the player can supply them. Map player commands to documented engine/player methods or supported media keys; handle failure visibly. A native website player with no capability API remains valid: let the site render its own player controls, forward supported remote keys through the inherited host, and expose CruizTV-owned exit/return only. Do not cover native controls with duplicate decorative controls.

### 11.3 Action matrix: movie/series and live sports

| Action | On-demand | Live | Behavior |
|---|---|---|---|
| Back / Exit fullscreen | Required | Required | Return to browser without reloading. |
| Play/Pause | Supported only | Supported only | Actual state or native remote behavior; no fake pause icon when state unknown. |
| Seek / timeline | If seekable and real duration | Only actual DVR window | Clamp to range; send on committed seek/debounced repeat; no guessed elapsed/total. |
| Rewind/forward 10s | If seekable | If DVR seekable | Clamp within actual range. |
| Previous/Next episode | Real supported navigation only | Omit | Do not guess series structure or scrape sources. |
| Live / Go Live | Omit | Only known live status / supported live edge | LIVE indicator only from reliable metadata or explicit source context labelled as such; Go Live requires a real live-edge command. No fake delay. |
| Quality | Supported only | Supported only | Real options (including Auto only if provided). |
| Captions / subtitles | Supported only | Supported only | Actual tracks, actual selection and Off if available. |
| Audio / language | Supported only | Supported only | Actual tracks; TV hardware volume remains primary. |
| Playback speed | Supported only | Supported only, normally omit | Only advertised rates. |
| Fit/Fill/aspect | Supported only | Supported only | No unexpected crop/stretch. |
| Mute/volume | Supported only | Supported only | Avoid intercepting hardware volume. |
| More / player options | If actions exist | If actions exist | Capability-filtered settings; always provide app-owned fullscreen exit. |
| Hide/show controls | Required | Required | Auto-hide after ~5s of inactivity when safe; no hide while modal/IME or control interaction is active. |
| Playback/network error | Required | Required | Display only known failure, allow supported retry and return; no silent reset or unsafe fallback. |

Reference `01-screens/06-fullscreen-video.png`, `03-playback/01-live-sports-controls.png`, `02-controls-hidden.png`, `03-playback-options.png`. The artwork and labels depict a capable hypothetical player; only the app-owned chrome is a universal requirement. Video renders full-bleed without sidebar or persistent toolbar; the overlay uses a restrained scrim, focused control and real state. For unknown media type, default to the native player rather than assuming duration/live status. When fullscreen controls are hidden, supported remote input can reveal the app controls without sending the same event twice. If native controls already handle an input, do not consume it again.

## 12. TV remote, focus and Back policy

Use the existing Activity screen Back dispatcher as the single owner of Back across the TV shell and engine. Preserve upstream key dispatch and integrate the Compose focus system at chrome boundaries. Use Android system Back mechanisms appropriate to the selected host/API, rather than handling Back both globally and per composable. Key repeat is expected; debounce discrete actions while preserving continuous cursor/seek movement.

| Context | D-pad / OK | Back | Additional behavior |
|---|---|---|---|
| Launcher | Focus traversal / activate | Previous route; at root Android | Options through accessible visible action; optional long OK. |
| Form / IME | Focus fields / edit | IME dismiss, then form dirty confirmation if needed | Native TV keyboard; preserve draft/focus. |
| Browser chrome | Traverse actions; Down into website | Return focus to content, keeping chrome visible | Restore affordance reachable on basic remote. |
| Web content | Upstream cursor/direct focus; OK activates website | Web history after higher-priority layers closed | Respect engine, no duplicate key handling. |
| Immersive browser | Website interaction | Reveal chrome first | Do not immediately navigate page history while chrome is hidden. |
| Fullscreen native video | Website-supported key handling | Exit fullscreen if no app/native layer remains | TV volume keys handled by system. |
| App video overlay | Focus actions; seek only when focused | Dismiss overlay, then next Back exits fullscreen | Freeze auto-hide during active interaction. |
| Modal / menu | Confined to active layer | Dismiss top layer | Restore invoking control; do not forward event to page behind it. |

Back priority: Android IME → active app modal/menu → app video overlay → video fullscreen → immersive browser chrome → browser web history → return to origin launcher route → prior launcher route → Android root. Let existing native player/dialog consume Back first when appropriate, and then dispatch only if not handled. With visible chrome focused, Back transfers focus to the page and consumes that press. With visible chrome and the page focused, the next Back navigates history or returns to the origin. Explicit Home and explicit exit-fullscreen actions target their own destination and are not aliases of browser Back.

### 12.1 Visual system and accessibility

Use `06-specs/design-tokens.json`. Match approved layouts, not exact generated pixels. Use text/icons from a single design vocabulary; no copyrighted example artwork, placeholder sites or sample ad statistics in release. Stable source icons are sufficient for MVP. Use a shared TV `MaterialTheme`, not a mix of incompatible mobile and TV Material themes.

| Token | Baseline |
|---|---|
| Canvas | 16:9 design reference, 1920×1080 px; responsive layout in actual dp, test 720p/1080p/4K |
| Colors | Background `#0B0D14`, surface `#171B26`, elevated `#222635`, border `#383D50`, primary `#8B5CF6`, focus `#C4B5FD`, text `#F8FAFC`, secondary `#ABB3C7`, success `#4ADE80`, destructive `#F87171` |
| Typography | Display 32sp, title 26sp, section 21sp, body 18sp, supporting 14sp; adjust after real-device readability checks. Use system sans-serif unless a licensed Inter font is available. |
| Layout | Initial safe margin 32dp, rail 176dp expanded, spacing 16dp, card radius 12dp, button radius 10dp; adapt rather than hardcode resolution. |
| Focus | At least 48dp focusable target height, ideally 56dp for primary actions; 3dp pale-violet outline, optional 1.035 scale, ~140ms animation. |
| Contrast | High contrast, actual focus distinct from selected destination; never rely on color alone. |

Use one focusable target per card with a visible accessible Options pathway; avoid nested conflicting focus actions. Reorder via menu or explicit actions. Ensure LazyRow/LazyColumn/LazyVerticalGrid bring focused items into view; reserve room for scale/border. Restore focus by stable ID after menu/dialog/navigation. Use meaningful semantics/content descriptions and focused action labels; don't make decorative icons separate focus targets. Implement empty/error/loading states with actionable text and no focus trap. Pause animation or use simpler transitions where needed for low-memory TV devices. Test from normal sofa distance. Reuse platform accessibility and keyboard behavior.

### 12.2 Overlays and transient states

Implement as shared focusable dialogs/menus, not independent browser routes. Use `04-overlays/` plus browser/playback references.

| Overlay | Required behavior |
|---|---|
| Source options | Open, edit, pin, favorite, move up/down, enable/disable, inspect site protection and delete. Show current flags. |
| Browser quick menu | Real actions from section 9; only supported items. |
| Site protection | Effective state, inherit/on/off where supported, reload if required; never imply unsupported scope. |
| Exit browser / discard edits | Clear consequence, Cancel initially focused, explicit confirm. |
| Delete source | Confirm source name, remove only source record, restore next focus. |
| URL entry | Native keyboard, validation, submit/cancel. |
| Network error | Error summary, retry where appropriate, return. |
| Popup notification | Actual event, brief and non-focus-stealing. |
| Loading | Inline progress/Stop, initial overlay if needed; no simulated percentage. |
| Remote guide | Actual tested key bindings and menu fallback. |
| Empty library | Add Source CTA; no fake sources. |
| Player options | Actual capabilities/track lists; only real commands. |
| Clear data / permission / unsupported action | Correct scope, safe default, truthful explanation. |

## 13. Error handling, performance and privacy

Define typed errors for URL validation, duplicate source, storage failure, unsupported operation, navigation failure, TLS/security, render-process loss and playback unavailable. Surface friendly messages and relevant recovery actions. Keep engineering errors redacted in local debug logs. Avoid blanket catch of cancellation; rethrow coroutine cancellation. Recover from WebView renderer termination through its documented lifecycle or return to launcher with explicit reload; never attach a destroyed view. If the network drops during video, do not start an unbounded retry loop; allow the site/player and bounded explicit retry to handle it. No automatic replay after process death.

The launcher targets are approximately 3 seconds cold and 1 second on warm re-entry. Measure until the first launcher control holds focus and accepts D-pad input. The single Phase 0 debug activity launches (4,239 ms cold and 3,374 ms warm) measured a different endpoint. For the Phase 1 gate, record five cold starts after process stop and five returns from the same live page on the TCL. Report median and range separately with build type and WebView version. Retain a trace for a missed target before changing engine initialization.

For hardening, measure frame timing over a fixed remote-navigation sequence and sample memory across repeated transitions and 30 minutes of playback. Check for persistent memory growth, duplicate surfaces or audio continuing after exit.

## 14. Test strategy and acceptance gates

Keep inherited tests passing; use unit tests for new pure logic, integration tests for adapters/DB, Compose instrumentation for focus/navigation, and real hardware smoke tests. Test controlled pages and authorized test media with deterministic expected behavior. Never rely on an uncontrolled public streaming page for every CI assertion.

| Area | Required cases |
|---|---|
| URL/data | Canonical duplicates, malformed hosts/unsafe schemes, query/fragment preservation, validation, reorder transactions, delete behavior, enabled filters, pin/favorite persistence, migration without losing existing data. |
| State | Fake repository/browser port, loading-to-ready/error, stale callback rejection, action deduplication, invalid form saves, settings effective/unsupported states. |
| Browser | Back/forward availability, reload/stop, home return, URL input, save page, cursor and chrome/content transfer, immersive restore, main-frame vs subresource errors, no reload on recomposition. |
| Protection | Known blocked/allowed resources and popups, two sources on one host in separate tabs, explicit host change, a global-default change and redirect to a host with a different policy. Compare the displayed rule with requests observed by a controlled fixture. Cover TLS failure and unsafe URI/download handling. |
| Playback | Enter/exit native fullscreen without duplicate session/audio; capability combinations; real VOD seek if supported; non-seekable live (no slider/Go Live); unknown capabilities; error/retry; no stuck wake lock. |
| Focus | D-pad only through every route/menu/field, restore focused ID, delete focused item, no traps/clipping, repeated Back, no Menu-key remote, native IME. |
| Lifecycle | Rotate/recreate where applicable, app background, process kill/relaunch, network loss, repeat open/close, long playback, renderer recovery. |
| Release | TV launcher banner, no touch requirement, unique app ID, signed APK install/update, release R8/reflection compatibility, no upstream auto-update, no production debug bridge, credits/license. |

CI should run the discovered selected variant's assemble, unit tests, lint and migration tests; add emulator instrumentation where feasible. Use upstream fake engine/test fixture conventions when present, not actual internet for unit tests. Screenshot compare the primary seven screens and relevant browser/player states; verify 720p/1080p and the real TV's display settings. Track actual failures, skipped tests and limitations. Use the [design acceptance checklist](docs/design/06-specs/acceptance-checklist.md) for the release review.

## 15. Phased Codex execution plan

Implement each phase in a separate reviewable commit/PR. Do not advance past a failed gate without recording the defect and an explicit decision. Parallel agents can work on nonoverlapping package areas after contracts are agreed; one integration owner handles Gradle, schema, navigation and engine host changes. Avoid simultaneous edits to the same core files. Use small tasks and do not rewrite a working engine to satisfy a screenshot.

| Phase | Deliverables | Gate |
|---|---|---|
| 0 — Baseline · verified | Unmodified WebView build, toolchain, license, integration map, emulator and TCL smoke tests. | Build, regression counts and controlled playback recorded. Owner sites and physical remote acceptance remain open. |
| 1 — Foundation · implemented | TV Compose host, empty launcher, Open URL, theme/focus, fork ID/branding and updater removal. Add selected-variant assemble, JVM suites and lint to CI. | Pass the session and focus check below. Verify external VIEW intents, phone entry, both TV sizes, updater configuration and launcher timing. |
| 2 — Local sources | Add the source DAO through the active profile, export the Room schema, implement Add/Edit, Manage, search, filters and ordering. Set and inspect the backup rules in §10. | Migrate a populated prior schema with existing tabs, history and bookmarks intact. Verify duplicate/concurrent saves, restart persistence, profile isolation and focus after edit/delete. |
| 3 — Home & settings | Wire pinned sources, favorites, real visits, quick actions, scoped clearing and credits. | One OK opens an enabled source. Back restores the invoking card. Verify empty states, preferences after restart and screenshots on TV. |
| 4 — Browser integration | Extend the Phase 1 adapter with toolbar, address entry, progress, errors, site protection and immersive mode. | Verify Back/Forward/Stop, chrome-to-page focus, same-host and redirect policy in §10, TLS handling and authorized-site compatibility. Record pending cases by site. |
| 5 — Fullscreen | Retain the inherited surface, bind supported live/VOD controls and provide an app-owned exit. | Verify a seekable clip, non-seekable live and website-player fallback. Back exits once, restores focus and leaves a single audio stream. |
| 6 — Hardening | Exercise recreation, renderer loss, accessibility, visual fidelity and sustained playback. | Review the seven screens at 720p/1080p, complete a physical-remote walkthrough and a 30-minute TCL soak. Record observed failures, skips and owner-site results. |
| 7 — Delivery | Signed APK, upgrade instructions, release notes, attribution and test evidence. | Tie tag, tested commit, version code and signed APK checksum together. Install beside upstream and upgrade a previous fork build on the TCL with sources preserved. |

**Phase 1 session and focus check**

1. Start with an empty library. From the TV launcher, select Open URL with the D-pad and load a controlled test page. Give the page a fresh document marker on every load and an editable field. Keep the fixture in test tooling.
2. Enter a value, toggle browser chrome, return to the launcher and verify focus is back on Open URL. Resume the existing page through a visible action available when a live tab exists. The marker, field value and tab must survive, with one main-document request across the round trip.
3. Repeat using arrows, OK and Back with no Menu key. Check that each press reaches one owner, then background and reopen the app. Test process death separately against §8. Record the fixture result and screenshots in the phase review before starting the source schema.

Phase reports in `docs/IMPLEMENTATION_LOG.md`: objective, actual files changed, architectural decisions, build commands + exit status, tests run/pass/fail/skipped, screenshots, known limitations and next task. Keep comments focused on why (lifecycle, input ownership, policy), not on restating obvious code. Follow inherited style/lint and Kotlin naming; avoid unnecessary abstractions, duplicate UI and TODO-only production buttons. No fake implementation to satisfy a preview. Use preview fixtures only in debug/test source sets.

## 16. Installation, branding and license

- Application label: CruizTV (working name); use a new icon and TV banner. Set a unique `applicationId` such as `com.cruizp.tv` after verifying availability. Keep build IDs for optional Gecko variant distinct if later shipped; avoid original TV Bro IDs and artwork. Update manifests, provider authorities, intents, strings and resources; keep upstream class namespaces where needed. No claim of endorsement.
- Declare Android TV launcher support (`LEANBACK_LAUNCHER`, appropriate `android.software.leanback` feature, touchscreen not required), exported launcher activity as required by Android, internet access and only necessary other permissions. Audit all inherited mobile/companion/exported components and network endpoints; disable unused entry points safely, not by deleting internals blindly. Use actual SDK/minSdk from tested baseline and device compatibility. Landscape layout and TV banner are required.
- Upstream license inspected allows modified distribution under conditions, including retaining notices, new app name not containing the upstream product name, new icon/application ID and an in-app About attribution with source link. Preserve complete original license and applicable third-party notices; verify the license at the pinned revision and any ad-block list/assets terms before distribution. In About, identify the derivative and link to `https://github.com/truefedex/tv-bro`. Do not copy upstream secrets, signing identity, search partnership IDs or release/update endpoints.
- Local development: use Android SDK/platform-tools. Verify TV IP, actual developer options and wireless-debug method. Typical commands after supported ADB pairing/connection: `adb devices`, `adb shell getprop ro.build.version.sdk`, `adb shell getprop ro.product.cpu.abilist`, `adb install -r <verified-apk-path>`. For wireless pairing on supported systems use `adb pair <ip>:<pairing-port>` then `adb connect <ip>:<debug-port>`; older TVs may support `adb connect <ip>:5555`. Do not expose ADB to the internet. USB sideload is an alternative when supported. Turn off debugging when no longer needed.
- Signed release: keep keystore/credentials outside repo; use inherited secure signing configuration, stable signing key and monotonically increasing version code for updates. Store release APK/checksum and source commit. Do not promise downgrade without uninstall/data loss; document compatibility and backup/restore constraints. Never instruct agents to wipe data as a default migration workaround.

## 17. Open decisions and limitations (must be verified)

| Item | Current status / action |
|---|---|
| TCL and remote | Verified on Smart TV Pro G08, Android 12 / API 31, 32-bit ARM, WebView 157. Back and D-pad Right worked via ADB. A physical-handset walkthrough is pending. |
| Website compatibility | Controlled H.264 playback verified on TCL and emulator. Owner-authorized sites, live/DVR and sustained playback remain pending. |
| Baseline and engine | TV Bro 3.1.0 (86) generic WebView is pinned in §3. Evaluate a separate Gecko build only if target-site evidence warrants it. |
| Protection and player controls | Host override and global fallback are verified in source (§10). Validate effective filtering and playback controls on controlled pages and owner sites in Phases 4–6. |
| Release identity and assets | CruizTV and `com.cruizp.tv` are proposed. Confirm the production identity and use licensed launcher artwork before distribution. |
| Fork performance and delivery | Phase 1 measured first usable launcher focus on the TCL. Cold startup exceeds the proposed target. The phase review records the samples. Signed installation and upgrade belong to Phase 7. |

## 18. Reference material

Use the pinned build and source map in §3 when a moving reference differs from the tested revision. Links intentionally point to official upstream/Android docs rather than third-party summaries.

- TV Bro repository and README: https://github.com/truefedex/tv-bro
- Upstream agent guidance (current master; version-sensitive): https://github.com/truefedex/tv-bro/blob/master/AGENTS.md
- Upstream module configuration: https://github.com/truefedex/tv-bro/blob/master/settings.gradle.kts
- Upstream build flavors and signing: https://github.com/truefedex/tv-bro/blob/master/app/build.gradle.kts
- Upstream releases: https://github.com/truefedex/tv-bro/releases
- Upstream license: https://github.com/truefedex/tv-bro/blob/master/LICENSE.md
- Android architecture recommendations: https://developer.android.com/topic/architecture/recommendations
- Compose for TV: https://developer.android.com/training/tv/playback/compose
- Compose / View interoperability: https://developer.android.com/develop/ui/compose/migrate/interoperability-apis/views-in-compose
- Create and run a TV app: https://developer.android.com/training/tv/get-started/create
- TV adaptive design: https://developer.android.com/develop/adaptive-apps/guides/tv/build-adaptive-apps-for-tv
- WebChromeClient fullscreen callback: https://developer.android.com/reference/android/webkit/WebChromeClient
- WebViewClient navigation/interception: https://developer.android.com/reference/android/webkit/WebViewClient

## 19. Next implementation task

The next implementation phase is the local source library in §15. Use the active profile’s Room database and retain the session and focus behavior established by Phase 1. Carry the measured cold-start gap into performance work. [Phase 1 review](docs/IMPLEMENTATION_LOG.md#phase-1--tv-launcher-foundation)

**Definition of MVP success:** on a verified compatible TCL, the owner can save a website, launch it with the remote, browse using reliable real controls and protection, enter/exit video fullscreen, and return to the correct launcher state. All displayed options are backed by actual capabilities; the application persists its local settings and sources, and is installable as a signed TV APK. No backend or unsupported streaming promises.
