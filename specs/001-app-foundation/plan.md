# 001 - App Foundation: Technical Plan

Status: Draft. Read `spec.md` first. Rules cited as `C-xxx` are in the constitution.

## 1. Approach

Brownfield: audit first, then adapt. Build the foundation in small vertical layers so each layer is testable before the next depends on it: build config -> container -> core error model -> JSON and PATCH helper -> networking -> session -> MVVM conventions -> shell.

## 2. Target package layout

```text
com.example.agroclima
├── AgroClimaApp.kt                 Application, owns AppContainer
├── di/AppContainer.kt              lazy singletons (json, okHttp, retrofit, sessionStore, sessionEvents, dispatchers)
├── core/
│   ├── result/AppResult.kt  AppError.kt  ApiErrorKind.kt  FieldIssue.kt
│   ├── result/SafeApiCall.kt  ErrorMapper.kt
│   ├── dispatch/AppDispatchers.kt  (injected for tests)
│   └── paging/Pagination.kt  PagedResult.kt  PagingLoader.kt
├── data/
│   ├── remote/ ApiClientFactory.kt  AuthInterceptor.kt  JsonProvider.kt  PatchBody.kt
│   ├── remote/dto/ErrorEnvelopeDto.kt
│   ├── local/session/ SessionStore.kt  DataStoreSessionStore.kt  TokenCipher.kt
│   └── session/ SessionManager.kt  (clear + emit once)  SessionEvents.kt
├── domain/model/                   (empty in 001)
└── ui/
    ├── MainActivity.kt  AppChrome.kt  ChromeConfig.kt
    ├── common/ Loadable.kt  UiEvent.kt  ViewModelFactories.kt  FragmentExt.kt
    └── placeholder/PlaceholderFragment.kt
```

If the existing project already uses different package names, keep what works and map it in `baseline-audit.md`; do not move files just for aesthetics (C-BASE-04). New code goes in the layout above.

## 3. Key decisions

| ID | Decision | Reason |
|----|----------|--------|
| D-001-1 | Retrofit services are `suspend` functions returning DTOs and throwing `HttpException`; `safeApiCall` maps exceptions. | Simplest consistent pattern; keeps services thin. |
| D-001-2 | Error body is parsed inside `ErrorMapper` from `HttpException.response()?.errorBody()`. | One place knows the error envelope. |
| D-001-3 | Public endpoints are marked with `@Headers("X-Public: true")`, stripped by the interceptor. | No hardcoded URL list; explicit at the declaration. |
| D-001-4 | Session invalidation lives in `SessionManager` (clear token + emit once, guarded by an atomic flag reset on `saveToken`). | Prevents duplicate navigation on concurrent 401s. |
| D-001-5 | Token cipher: `AndroidKeyStore`, AES, GCM, `NoPadding`, 256-bit key, alias `agroclima_session_key`, IV produced by the cipher on each encryption. | Meets `C-SEC-01` without extra libraries. |
| D-001-6 | PATCH bodies are `JsonObject`. | `explicitNulls = false` would otherwise erase intentional nulls. |
| D-001-7 | One navigation graph file; destinations switch the chrome through `ChromeConfig` keyed by destination id. | Keeps back stack handling simple under time pressure. |
| D-001-8 | Timeouts are defaults (15/30/30 s). Photo upload (spec 006) may override per call. | Reasonable starting values, adjustable. |
| D-001-9 | Bottom bar uses `NavigationUI.setupWithNavController` and an `OnBackPressedCallback` implementing FR-001-13. | Standard components. |
| D-001-10 | The four bottom-bar icons (outlined and filled) are created here because the menu needs them; spec 002 owns every other icon and must not duplicate these. | Avoids a circular dependency 001 <-> 002. |

## 4. Sequence: authenticated request and expiry

```text
Fragment -> ViewModel -> Repository -> safeApiCall { api.call() }
                                     └─ OkHttp: AuthInterceptor
                                          ├─ token present and not X-Public -> add Authorization
                                          └─ response 401 and authenticated
                                               -> peek error body code
                                               -> SESSION_EXPIRED | UNAUTHORIZED | unreadable
                                                    -> SessionManager.invalidate()  (clear, emit once)
safeApiCall maps HttpException -> AppResult.Failure(AppError.Api(...))
MainActivity collects SessionEvents.expired -> navigate(Welcome, clear stack) + snackbar
```

## 5. Dependency catalog entries (names only)

Libraries: core-ktx, appcompat, material, constraintlayout, fragment-ktx, activity-ktx, lifecycle-viewmodel-ktx, lifecycle-runtime-ktx, navigation-fragment-ktx, navigation-ui-ktx, kotlinx-coroutines-android, retrofit, retrofit kotlinx-serialization converter (verify the artifact that matches the chosen Retrofit major version), okhttp, okhttp logging-interceptor (debug only), kotlinx-serialization-json, datastore-preferences.

Test: junit, kotlinx-coroutines-test, okhttp mockwebserver, androidx test ext-junit, espresso-core, androidx test runner.

Plugins: android application, kotlin android, kotlin serialization, ksp, androidx navigation safeargs (kotlin).

Do not add Room, WorkManager, Glide, MapLibre or Firebase here.

## 6. Test strategy

| Target | Type | Tool |
|--------|------|------|
| `ErrorMapper`, `safeApiCall` | Unit | MockWebServer plus real Retrofit |
| `AuthInterceptor`, `SessionManager` | Unit | MockWebServer, fake `SessionStore` |
| `patchBody`, JSON policy | Unit | JUnit |
| `PagingLoader` | Unit | coroutines-test |
| `TokenCipher`, `DataStoreSessionStore` | Instrumented | AndroidX Test (needs Keystore) |
| Shell behavior (AC-001-14, 15) | Manual plus one Espresso test if time allows | Emulator |

## 7. Risks

| Risk | Mitigation |
|------|------------|
| Existing code conflicts with the layout | Audit first; keep working code; map deviations |
| Keystore behaves differently across devices or emulators | Fail safe: discard token and sign out on any decryption exception |
| `X-Public` header leaking to the server | Dedicated test (AC-001-07) |
| Navigation back stack with bottom bar is fiddly | Keep a single graph, test AC-001-14 early |
| Backend returns non-envelope errors (proxy HTML, empty body) | `ErrorMapper` falls back to status-based kind |

## 8. Out of this plan

Theme and components (002). Login and splash logic (003). Room database (first consumer). Backend work: none.
