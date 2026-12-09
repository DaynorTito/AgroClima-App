# 001 - App Foundation: Tasks

Status: Draft. Order matters. Tick a box only when the "Done when" column is satisfied (C-TEST-03). Commit message format: `T-001-nn: summary`.

Before starting: read constitution, `spec.md`, `plan.md`.

| Tag | Meaning |
|-----|---------|
| [MOBILE] | Android work in this repository |

## Tasks

- [x] **T-001-01 [MOBILE] Baseline audit**
  - Objective: understand the existing project before changing it.
  - Files: `docs/architecture/baseline-audit.md` (new). Reads the whole project.
  - Depends on: none.
  - Work: build the project and record the result; list modules, packages, screens, resources and dependencies; list deviations from the constitution (stack, packages, Compose usage, hardcoded strings or colors, secrets, deprecated libraries); decide per item keep, change or remove; record Gradle values and current versions.
  - Done when: AC-001-01 holds; if the build fails, the fix is committed and the build passes.
  - Evidence: `docs/architecture/baseline-audit.md`; `cd AgroClima && ./gradlew assembleDebug testDebugUnitTest` passed after removing duplicate TOML catalog entries.

- [x] **T-001-02 [MOBILE] Gradle configuration and version catalog**
  - Objective: FR-001-02, FR-001-03, FR-001-15 (build side).
  - Files: `gradle/libs.versions.toml`, root and app Gradle files, `local.properties` handling.
  - Depends on: T-001-01.
  - Work: set the fixed build values; enable ViewBinding and BuildConfig; add plugins; move every version to the catalog; add only the dependencies of spec section FR-001-03; define `API_BASE_URL` per build type (section 6.1), failing the release build when unset; remove unused or duplicated dependencies.
  - Done when: AC-001-02, AC-001-03, AC-001-04 hold; chosen versions are written into `baseline-audit.md`.
  - Evidence: `cd AgroClima && ./gradlew assembleDebug testDebugUnitTest` passed; BuildConfig override verified; release build rejected an empty URL; duplicate declarations removed and versions recorded in `docs/architecture/baseline-audit.md`.

- [x] **T-001-03 [MOBILE] Package skeleton and AppContainer**
  - Objective: FR-001-04.
  - Files: `AgroClimaApp.kt`, `di/AppContainer.kt`, `core/dispatch/AppDispatchers.kt`, `AndroidManifest.xml` (application name).
  - Depends on: T-001-02.
  - Done when: the app starts; `AppContainer` is reachable from any Fragment through the extension created in T-001-08 (stub allowed until then); package folders exist.
  - Evidence: `./gradlew assembleDebug` passed; installed and launched `com.example.agroclima/.ui.MainActivity` on Xiaomi `24115RA8EG`; the merged manifest registers `AgroClimaApp`, which creates one `AppContainer`.

- [x] **T-001-04 [MOBILE] Test infrastructure**
  - Objective: FR-001-16.
  - Files: `src/test/.../MainDispatcherRule.kt`, `src/test/.../fakes/`, `src/test/.../MockWebServerHelper.kt`, `src/androidTest` setup.
  - Depends on: T-001-03.
  - Done when: one trivial test in each source set runs green with `./gradlew testDebugUnitTest` and `connectedDebugAndroidTest` (or the emulator run).
  - Evidence: `./gradlew testDebugUnitTest connectedDebugAndroidTest` passed on Xiaomi `24115RA8EG`; added `MainDispatcherRule`, `FakeAppDispatchers` and `MockWebServerHelper`.

- [x] **T-001-05 [MOBILE] Result and error model**
  - Objective: FR-001-07 (types and mapper).
  - Files: `core/result/*`, `data/remote/dto/ErrorEnvelopeDto.kt`, tests.
  - Depends on: T-001-04.
  - Work: types from spec 6.2; `ErrorMapper` with the kind table; `safeApiCall`; `204` support.
  - Done when: AC-001-05 and AC-001-06 pass.
  - Evidence: `ErrorMapperTest` covers documented HTTP status/code mappings, field details and malformed error bodies; `SafeApiCallTest` covers I/O/timeouts, malformed success JSON and a 204 response; `./gradlew assembleDebug testDebugUnitTest` passed.

- [x] **T-001-06 [MOBILE] JSON policy and PATCH body helper**
  - Objective: FR-001-06.
  - Files: `data/remote/JsonProvider.kt`, `data/remote/PatchBody.kt`, tests.
  - Depends on: T-001-05.
  - Done when: AC-001-09 and AC-001-10 pass.
  - Evidence: `PatchBodyTest` verifies omitted, set, explicit-null and serialized JSON semantics; `JsonProviderTest` verifies unknown-key tolerance, missing nullable fields and encoding defaults; `./gradlew assembleDebug testDebugUnitTest` passed.

- [x] **T-001-07 [MOBILE] Secure session store**
  - Objective: FR-001-09.
  - Files: `data/local/session/TokenCipher.kt`, `SessionStore.kt`, `DataStoreSessionStore.kt`, androidTest.
  - Depends on: T-001-04.
  - Done when: AC-001-11 passes on an emulator.
  - Evidence: `DataStoreSessionStoreTest` verifies token round-trip without plaintext persistence and clears tampered ciphertext; `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` passed on Xiaomi `24115RA8EG`.

- [x] **T-001-08 [MOBILE] Session manager, auth interceptor and API client**
  - Objective: FR-001-05, FR-001-08.
  - Files: `data/session/SessionManager.kt`, `SessionEvents.kt`, `data/remote/AuthInterceptor.kt`, `ApiClientFactory.kt`, wiring in `AppContainer`, tests.
  - Depends on: T-001-05, T-001-06, T-001-07.
  - Done when: AC-001-07, AC-001-08, AC-001-12 pass.
  - Evidence: `AuthInterceptorTest` verifies authenticated/public headers, expiry de-duplication and invalid-credential handling; `ApiClientFactoryTest` verifies timeouts, JSON Accept header and no release logger; `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` passed on Xiaomi `24115RA8EG`. Replaced the draft Gson client with the single container-owned Retrofit client.

- [x] **T-001-09 [MOBILE] MVVM conventions and paging helpers**
  - Objective: FR-001-10, FR-001-11.
  - Files: `ui/common/Loadable.kt`, `UiEvent.kt`, `ViewModelFactories.kt`, `FragmentExt.kt`, `core/paging/*`, tests.
  - Depends on: T-001-03, T-001-05.
  - Done when: AC-001-16 passes; a sample ViewModel in a test uses the factory and exposes a `StateFlow<Loadable<...>>`.
  - Evidence: `PagingLoaderTest` verifies the 5-item prefetch threshold, total stop, filter reset and failed-page retry; `AppViewModelFactoryTest` creates a `StateFlow<Loadable<...>>` ViewModel from `AppContainer`; `UiEventTest` verifies one-shot delivery; `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` passed on Xiaomi `24115RA8EG`.

- [x] **T-001-10 [MOBILE] Application shell**
  - Objective: FR-001-12, FR-001-13, FR-001-14.
  - Files: `ui/MainActivity.kt`, `ui/AppChrome.kt`, `ui/ChromeConfig.kt`, `res/layout/activity_main.xml`, `res/navigation/nav_graph.xml`, `res/menu/bottom_nav_menu.xml`, four bottom-bar icons (outlined and filled), `ui/placeholder/PlaceholderFragment.kt`, shell strings and minimal Material 3 base-theme compatibility.
  - Depends on: T-001-08, T-001-09.
  - Work: single Activity, NavHost, toolbar, bottom bar; chrome registry; back callback; edge-to-edge and insets; session-expired observer with snackbar.
  - Done when: AC-001-14, AC-001-15, AC-001-17 hold.
  - Evidence: `MainActivityShellTest` verifies Splash/Welcome/root navigation, tab restoration, Back behavior and session expiry navigation/snackbar on Xiaomi `24115RA8EG`; `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` passed. The app theme parent is Material 3 only to support the shell components; spec 002 still owns its tokens and polished styles.

- [x] **T-001-11 [MOBILE] Manifest and security hardening**
  - Objective: FR-001-15.
  - Files: `AndroidManifest.xml`, `src/debug/res/xml/network_security_config.xml`, debug manifest overlay, `.gitignore`.
  - Depends on: T-001-02.
  - Done when: AC-001-13 holds; `local.properties` is ignored by Git.
  - Evidence: merged manifests verified for debug and release; release has no platform permission beyond `INTERNET`, backup disabled and cleartext disabled. AndroidX Core's required private signature permission is retained. Debug cleartext is limited to `10.0.2.2` and `localhost`. `git check-ignore` confirms `AgroClima/local.properties` is ignored.

- [x] **T-001-12 [MOBILE] Verification and close-out**
  - Objective: prove the whole spec.
  - Files: `baseline-audit.md`, `specs/001-app-foundation/spec.md`, `README.md`, and any baseline-only unused starter stack/dependencies found during verification.
  - Depends on: all above.
  - Work: remove the unused Compose template/theme and dependencies to keep the project XML-only; verify all acceptance criteria and update status/evidence.
  - Done when: every `AC-001-xx` is verified and ticked in this file with evidence (test name or manual note); spec status set to `Implemented`; any spec change discovered along the way is written back into `spec.md`.
  - Evidence: all acceptance criteria below have evidence; catalog aliases and version keys were checked for unused entries; no Compose or LiveData source remains. The final Gradle build, unit tests, release/debug manifest tasks and all 9 connected tests passed on Xiaomi `24115RA8EG`.

## Acceptance checklist (copy evidence here)

| AC | Evidence |
|----|----------|
| AC-001-01 | `docs/architecture/baseline-audit.md` |
| AC-001-02 | `cd AgroClima && ./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest processDebugManifest processReleaseManifest -PapiBaseUrl=https://example.invalid/api/v1/` |
| AC-001-03 | Gradle `android` configuration in `AgroClima/app/build.gradle.kts` |
| AC-001-04 | Catalog alias/version-key usage check; `AgroClima/gradle/libs.versions.toml` and `AgroClima/app/build.gradle.kts` |
| AC-001-05 | `ErrorMapperTest`, `SafeApiCallTest` |
| AC-001-06 | `SafeApiCallTest.acceptsNoContentResponseWithoutParsingABody` |
| AC-001-07 | `AuthInterceptorTest.addsBearerHeaderForAuthenticatedRequestsAndStripsPublicHeaders` |
| AC-001-08 | `AuthInterceptorTest.concurrentExpiredResponsesClearAndEmitOnce`, `AuthInterceptorTest.invalidCredentialsDoNotInvalidateSession` |
| AC-001-09 | `PatchBodyTest.distinguishesOmittedValueAndExplicitNullFields` |
| AC-001-10 | `JsonProviderTest` |
| AC-001-11 | `DataStoreSessionStoreTest` on Xiaomi `24115RA8EG` |
| AC-001-12 | `ApiClientFactoryTest.releaseClientHasNoLoggingInterceptor`; no `Level.BODY` in app source |
| AC-001-13 | Debug/release merged manifest reports; AndroidX private signature permission allowed by clarified criterion; `git check-ignore -v AgroClima/local.properties` |
| AC-001-14 | `MainActivityShellTest.placeholderFlowShowsRootChromeAndPreservesTabAfterRecreation`, `MainActivityShellTest.backFromNonHomeRootReturnsHomeAndBackFromHomeFinishes` |
| AC-001-15 | `MainActivityShellTest.sessionExpiryClearsNavigationAndShowsMessage` |
| AC-001-16 | `PagingLoaderTest`, `AppViewModelFactoryTest` |
| AC-001-17 | Shell layouts, navigation labels and Kotlin contain no hardcoded user-visible strings |
