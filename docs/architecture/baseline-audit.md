# Android Baseline Audit

Audit date: 2026-12-09
Scope: existing Android client in `AgroClima/`, before foundation implementation.

## Build result

The initial build could not configure Gradle because `gradle/libs.versions.toml` defined `retrofit`, `cameraX` and `converter-gson` more than once. The repeated definitions were removed without changing dependency versions. T-001-02 then centralized plugin and dependency versions, enabled BuildConfig and added the required foundation libraries.

Verification:

- `cd AgroClima && ./gradlew assembleDebug testDebugUnitTest` — passed after T-001-01 and T-001-02.
- `./gradlew generateDebugBuildConfig -PapiBaseUrl=https://example.invalid/api/v1/` — generated the configured debug URL.
- `./gradlew assembleRelease -PapiBaseUrl=` — failed with the expected missing-release-URL message.
- Final T-001 verification: `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest processDebugManifest processReleaseManifest -PapiBaseUrl=https://example.invalid/api/v1/` — passed; all 9 instrumented tests passed on Xiaomi `24115RA8EG`.
- Gradle reported an experimental `android.disallowKotlinSourceSets=false` option and an Android SDK XML version warning. Neither prevented the build.

## Project and package inventory

- One Android Gradle project, `AgroClima`, with one application module, `:app`.
- Namespace and application ID: `com.example.agroclima`.
- Existing packages:
  - `data.local`: Room database, crop/plant entities, DAOs and entity mappers.
  - `data.mock`: demo crop, plant and species data.
  - `data.repository`: a plant repository backed by Room and demo data.
  - `data`: user preferences backed by DataStore.
  - `domain.model`: crop, plant, species and health models.
  - `domain.network`: Retrofit API, response/request models and client.
  - `ui`: welcome, login, registration, location, plant list/details, camera and settings screens.
  - `ui.viewmodel`: authentication and plant list/detail ViewModels, adapter and divider.
  - `ui.theme`: Compose theme, color and typography definitions.
  - `demo`: a collections exercise invoked by the launcher Activity.
- The project contains both XML/Fragment screens and Compose UI. The launcher `MainActivity` currently renders a Compose greeting and starts a separate plant-list Activity; it does not host the existing Navigation graph as the single app shell.
- Existing navigation resources cover welcome, login, registration, location, plant list and details. Additional Activities exist for the plant list, details and camera.
- Existing tests include example/template tests, a collection demo test, a repository test, a Room instrumentation test and an instrumentation template test.

## Build configuration and dependency versions

The configured Android values match the constitution:

| Setting | Existing value | Required value |
|---------|----------------|----------------|
| Namespace | `com.example.agroclima` | `com.example.agroclima` |
| Application ID | `com.example.agroclima` | `com.example.agroclima` |
| Compile SDK | 37 | 37 |
| Minimum SDK | 29 | 29 |
| Target SDK | 36 | 36 |
| Version code | 1 | 1 |
| Version name | `1.0` | `1.0` |

Versions recorded during the initial audit, before T-001-02:

| Alias | Version |
|-------|---------|
| Android Gradle Plugin | `9.1.1` |
| Kotlin | `2.2.10` |
| KSP | `2.2.10-2.0.2` |
| Core KTX | `1.10.1` |
| DataStore Preferences | `1.3.0` |
| AppCompat | `1.8.0` |
| Lifecycle Runtime KTX | `2.6.1` |
| Lifecycle ViewModel KTX | `2.9.4` |
| Activity Compose | `1.8.0` |
| Compose BOM | `2026.02.01` |
| Navigation Fragment/UI KTX | `2.10.2` |
| RecyclerView | `1.4.0` |
| Retrofit | `3.0.0` |
| OkHttp logging interceptor | `5.5.1` |
| CameraX | `1.4.2` |
| Room | `2.7.2` |
| JUnit | `4.13.2` |
| AndroidX JUnit | `1.1.5` |
| Espresso | `3.5.1` |
| Safe Args Gradle plugin | `2.10.2` |

T-001-02 selected or aligned these foundation dependency versions:

| Library or plugin | Version |
|-------------------|---------|
| AndroidX Activity KTX | `1.13.0` |
| AndroidX ConstraintLayout | `2.2.2` |
| AndroidX Fragment KTX | `1.9.1` |
| AndroidX Lifecycle Runtime/ViewModel KTX | `2.10.0` |
| Material Components | `1.14.0` |
| Kotlin Coroutines Android/test | `1.11.0` |
| Kotlin serialization runtime | `1.9.0` |
| OkHttp, logging interceptor and MockWebServer | `5.5.1` |
| AndroidX Test core/runner | `1.7.0` |
| Retrofit kotlinx.serialization converter | `3.0.0` |
| Kotlin serialization Gradle plugin | `2.4.20` |
| Safe Args Gradle plugin | `2.10.2` |

The Kotlin serialization plugin is aligned with AGP 9.1.1's Kotlin 2.4.20 runtime. KSP uses the decoupled KSP2 release `2.3.15`; the previous Kotlin/KSP plugin versions caused Kotlin metadata errors during compilation.

ViewBinding and BuildConfig are enabled. All dependency and plugin versions are in `gradle/libs.versions.toml`; the module Gradle file uses catalog aliases and no longer repeats dependency declarations. `API_BASE_URL` uses `http://10.0.2.2:3000/api/v1/` for debug by default, accepts `agroclima.apiBaseUrl` from the ignored local properties file or `-PapiBaseUrl`, and requires a configured value for release.

T-001-12 removed the unused Compose starter theme and dependencies to enforce the XML-only stack. Room and CameraX dependencies remain because existing Room and camera draft code still uses them; camera access is not exposed by the shell and its permission is deferred to spec 006. T-001-08 replaced the draft Gson-backed network client with the container-owned Retrofit/kotlinx.serialization client and removed the unused Gson converter.

## Existing resources and screens

- XML layouts exist for welcome, login, registration, location, plant list, plant details, camera, settings dialog and plant rows.
- Resource directories include launcher assets, a small set of custom drawables, light and night color/theme resources, strings, navigation, backup rules and data-extraction rules.
- The legacy theme initially extended the platform Material light theme. T-001-10 changed its parent to `Theme.Material3.DayNight.NoActionBar`; T-002-01 replaced legacy color resources with the spec's light/dark palette and theme attributes. Typography remains for T-002-02.
- Several screen labels, form labels and navigation labels are written directly in Kotlin or navigation XML. `strings.xml` contains Spanish user-facing camera strings, while the project constitution requires English.
- T-002-01 adds the design-token palette and T-002-02 bundles Outfit weights 400/500/600/700 with its SIL OFL 1.1 license; shared component styles, reusable state views and the debug gallery remain for their owning tasks.

## Architecture and integration findings

| Area | Existing state | Direction from constitution/specs |
|------|----------------|-----------------------------------|
| UI | Compose launcher plus multiple Activities and Fragments; navigation graph is not the launcher shell. | Keep one Activity, XML layouts, Fragments, Navigation Component and ViewBinding; remove the parallel Compose implementation as the owning tasks replace it. |
| State | Some ViewModels exist, but no shared `Loadable`, one-shot event or factory convention is present. | MVVM with `StateFlow`, lifecycle-aware collection and the shared helpers in spec 001. |
| Data layer | Room and a repository exist; the repository accepts `Context` and owns SharedPreferences for demo seeding. Retrofit models and service are under `domain.network`. No repository interface or remote/local source boundary exists. | Keep reusable domain concepts and Room work where compatible; move new network/DTO/repository responsibilities to the specified data packages as tasks require. |
| Network | Retrofit uses Gson and a singleton client with a hardcoded `http://localhost:3000/api/v1/` URL. The HTTP logging interceptor is configured at `BODY` level. | Use `BuildConfig.API_BASE_URL`, OkHttp with safe debug-only logging, kotlinx.serialization, typed error handling and a single app container. |
| Session/security | No encrypted session store or session-expiry flow is present. The manifest allows backup. `local.properties` is ignored and not tracked. | Implement the spec 001 Keystore/DataStore session design; disable backup and apply the specified manifest/network policy. |
| Manifest | Initially declared camera permission and camera feature, but not `INTERNET`; `android:allowBackup` was `true`. Camera and multiple screen Activities remain registered. | T-001-11's source manifest declares only `INTERNET` as a platform permission, disables backup, and limits debug cleartext to `10.0.2.2` and `localhost`. The merged manifest also includes AndroidX Core's required private signature permission for dynamic receivers. Camera permission is deferred to spec 006. |
| Persistence | Room schema has crop and plant entities. DataStore preferences coexist with SharedPreferences. Room is currently version 1 and exports schema. | Follow the owner specs for first-use Room ownership, keep preferences typed in DataStore, and do not use destructive migrations. |
| Demo/legacy code | Mock data, `CollectionsDemo`, a Compose greeting, and course/demo screens are part of the current app. The launcher logs collection-demo output. | Reuse only code that satisfies a product spec; remove exercise/demo paths when their owning task replaces them. Do not retain duplicate screen implementations. |

## Keep, replace or remove

| Existing item | Decision | Scope |
|---------------|----------|-------|
| Existing Android project, module, package ID and fixed Android build values | Keep | Foundation work must adapt the brownfield project. |
| Domain crop/plant models and Room mappings | Assess and keep compatible portions | Feature specs own any schema/model changes; do not mass-migrate them in the audit task. |
| Existing Fragment/XML screens and navigation resources | Replace or adapt incrementally | Spec 001 owns the shell; feature specs own their screens. |
| Compose launcher, Compose theme and Compose dependencies | Removed in T-001-10/T-001-12 | The app uses XML and Fragments only; no Compose source, plugin or dependency remains. |
| Mock data, collections exercise and demo-seeding path | Remove from production flows | Keep only if a test or an explicit spec requires it. |
| Retrofit singleton, Gson DTOs and hardcoded URL/body logging | Replaced in T-001-08 | Spec 001 owns client construction and error/session behavior. |
| SharedPreferences demo marker | Remove | It is not a product preference or persistence contract. |
| DataStore-backed settings | Reassess against owner specs | Keep only specified settings; token storage must use the encrypted session design. |
| Current theme, colors, strings and screen-specific styling | Replace incrementally | Spec 002 and owning screen specs provide the approved English resource system. |
| Template tests | Replace with behavior tests as tasks implement their contracts | Do not remove existing behavior tests before equivalent coverage exists. |

## Reference availability and follow-up

- The API client guide is available in the backend project at `AgroClimaService/docs/GUIA_API_CLIENTE.md`; backend changes remain outside this Android task.
- The architecture folder contains the decision log and traceability matrix. The backend and UI change registers are available under `docs/api/` and `docs/ui/`.
- The original UI Specification is not present as a separate read-only document in the workspace. Use the existing feature specs and approved UI change register; add the original reference when it becomes available rather than reconstructing it.
- The package structure and retained legacy decisions must be revisited by the foundation tasks as the implementation is replaced.

## Spec 003 implementation

- The existing `agroclima.db` is extended from Room schema v1 to v2 with the cached user profile table. A registered `Migration(1, 2)` adds only `user_profile`, preserving existing crop and plant rows.
- `AppContainer` and existing plant ViewModels now use the same `AgroClimaDatabase` singleton; logout clears every table in that database.
- The legacy auth ViewModel, duplicate login/register Retrofit contract, and placeholder location screen are replaced by the spec-owned repository and Fragment flows.

## Spec 004 implementation

- MapLibre Native Android `13.8.0` is pinned from Maven Central. Its published Android manifest declares no `minSdk` above the app's fixed minimum of 29; the merged manifest and debug build remain the implementation check.
- OpenFreeMap documents the Liberty style URL `https://tiles.openfreemap.org/styles/liberty` for MapLibre mobile clients. The same style is used in light and dark app themes because no dark style is documented.
- The MapLibre dependency contributes `INTERNET`, network-state, Wi-Fi-state and location declarations through manifest merging. AgroClima explicitly declares the two runtime location permissions required by spec 004 and requests them only when the user asks for device location.

## Spec 007 implementation

- The pre-existing `crops` and `plants` tables remain intact because the legacy plant table has a foreign key to `crops` and existing local rows must be preserved. Spec 007 remote summaries and drafts use separate `crop_cache` and `crop_drafts` tables added by the non-destructive Room v2-to-v3 migration.
- The new crop cache does not read or display legacy demo rows. `createdAt` is stored in the remote summary cache per the owner-approved BD-05 extension so Newest/Oldest sorting remains correct offline.
