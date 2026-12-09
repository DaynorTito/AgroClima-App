---
id: 001
name: app-foundation
status: Implemented
priority: P0
type: Mobile only (no backend change required)
depends_on: [constitution]
backend_entries: [] # BD-03 (SESSION_EXPIRED) is consumed but not required
---

# 001 - App Foundation

## 1. Objective

Bring the existing Android project to a verified technical baseline that every other spec builds on: build configuration, dependency management, package structure, manual dependency injection, networking core, error model, secure session storage, MVVM conventions, application shell (single Activity, navigation, toolbar and bottom bar behavior) and test infrastructure.

This spec delivers no business screen.

## 2. Scope

In scope:

- Audit of the existing project against the constitution.
- Gradle configuration and version catalog.
- `AppContainer` and package skeleton.
- Retrofit, OkHttp and kotlinx.serialization setup, JSON policy, PATCH body helper.
- `AppResult` / `AppError` model, error mapping, `safeApiCall`.
- Authentication interceptor, session invalidation, secure token store.
- MVVM conventions (`Loadable`, `UiEvent`, ViewModel factories), pagination helpers.
- `MainActivity`, navigation graph with placeholder destinations, toolbar and bottom bar visibility, back behavior, edge-to-edge.
- Manifest hardening, debug network security config.
- Unit and instrumented test infrastructure.

Out of scope: theme, colors, typography and shared components (spec 002); any real screen (003+); Room database creation (first spec that needs an entity); WorkManager, Glide, MapLibre and Firebase dependencies (added by their owner specs).

## 3. Actors

Developer or implementation agent. No end-user flows.

## 4. Preconditions

- The existing Android project opens and builds in Android Studio. If it does not, fixing the build is the first task (T-001-01).
- Access to the backend repository is NOT assumed. Backend stack, database, ORM and JWT lifetime are pending (`OI-01`, `OI-02` in the decision log).

## 5. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-001-01 | A baseline audit document `docs/architecture/baseline-audit.md` records: existing modules and packages, current Gradle and dependency state, existing screens and resources, which parts conflict with the constitution, and which legacy code is kept or removed. |
| FR-001-02 | Gradle uses exactly the values of `C-BASE-02`. ViewBinding and BuildConfig are enabled. KSP, kotlinx.serialization and Safe Args plugins are configured. |
| FR-001-03 | All dependency and plugin versions are declared in `gradle/libs.versions.toml`. Only dependencies used by this spec are added: core, appcompat, material, constraintlayout, fragment, activity, lifecycle (viewmodel and runtime), navigation (fragment and ui), coroutines, Retrofit, OkHttp (plus logging interceptor for debug only), kotlinx.serialization, DataStore Preferences. Test: JUnit, coroutines-test, MockWebServer, AndroidX Test, Espresso. Exact versions are chosen at implementation time and recorded in the audit. |
| FR-001-04 | The package skeleton of `C-ARCH-01` exists. `AgroClimaApp` (Application, registered in the manifest) creates one `AppContainer`. |
| FR-001-05 | A single `OkHttpClient` and a single `Retrofit` instance are built by the container with: base URL from `BuildConfig.API_BASE_URL`, `Accept: application/json`, timeouts (connect 15 s, read 30 s, write 30 s as defaults), `AuthInterceptor`, and a logging interceptor present only in debug builds at `BASIC` or `HEADERS` level with `Authorization` redacted. |
| FR-001-06 | JSON policy: `ignoreUnknownKeys = true`, `explicitNulls = false`, `encodeDefaults = false`. PATCH request bodies are `JsonObject`s built with a helper where a field is either omitted, set to a value, or set to explicit `null`. |
| FR-001-07 | `safeApiCall { }` wraps a Retrofit `suspend` call and returns `AppResult<T>`. It maps `HttpException`, `IOException` (including timeouts), serialization errors and anything else to an `AppError` (section 6.2). It never swallows an exception silently and never logs bodies. |
| FR-001-08 | `AuthInterceptor` adds `Authorization: Bearer <token>` to every request except those marked public. When an authenticated request returns `401` with code `SESSION_EXPIRED` or `UNAUTHORIZED` (or no readable code), the token is cleared and a `SessionEvents.expired` event is emitted at most once per active session. `401 INVALID_CREDENTIALS` is passed through untouched. |
| FR-001-09 | `SessionStore` persists the access token encrypted (Keystore AES-GCM key, random IV per encryption, `Base64(IV + ciphertext)` stored in DataStore). A decryption failure discards the token and behaves as signed out. |
| FR-001-10 | MVVM conventions exist as shared code: `Loadable<T>` (Loading, Content, Empty, Error), a one-shot `UiEvent` channel pattern, a ViewModel factory helper that reads from `AppContainer`, and `Fragment.appContainer` access. |
| FR-001-11 | `Pagination` DTO, `PagedResult<T>` and a `PagingLoader` helper implement: next page requested when the user is 5 items from the end, stop when loaded items reach `total`, restart from page 1 on filter change. |
| FR-001-12 | `MainActivity` hosts a `NavHostFragment`, a toolbar and a `BottomNavigationView` with Home, Crops, Alerts, Profile. A `ChromeConfig` registry decides per destination: toolbar visible, back arrow visible, bottom bar visible. Default for unregistered destinations: toolbar with back arrow, no bottom bar. |
| FR-001-13 | Back behavior: system Back on a root tab other than Home returns to Home; on Home it exits the app. The selected tab survives rotation. |
| FR-001-14 | The navigation graph contains placeholder destinations (Splash, Welcome, Home, Crops, Alerts, Profile) so later specs replace them without changing the shell. A session-expired observer in `MainActivity` navigates to Welcome, clears the back stack and shows the snackbar "Session expired. Log in again." |
| FR-001-15 | The app declares only `INTERNET` as a platform permission, sets `android:allowBackup="false"`, forbids cleartext in release, and allows cleartext only for local development hosts in a debug-only network security config. Dependency-generated private signature permissions required by AndroidX internals are allowed. |
| FR-001-16 | Test infrastructure exists: `MainDispatcherRule`, hand-written fakes, a MockWebServer helper, and an instrumented test setup. |

## 6. Technical contracts

### 6.1 Configuration

| Item | Rule |
|------|------|
| `API_BASE_URL` (debug) | Default `http://10.0.2.2:3000/api/v1/` (Android emulator alias of the host machine). Overridable with `agroclima.apiBaseUrl` in `local.properties` (needed for a physical device). |
| `API_BASE_URL` (release) | No default. The release build fails with a clear Gradle message if `agroclima.apiBaseUrl` (or `-PapiBaseUrl`) is not provided. Production URL is pending (`OI-05`). |
| Paths | Relative, without a leading slash, for example `auth/login`. |

### 6.2 Error model

```kotlin
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed interface AppError {
    data object Network : AppError                       // IOException, timeouts, no connectivity
    data class Api(
        val kind: ApiErrorKind,
        val status: Int,
        val code: String?,                               // raw error.code, kept even if unknown
        val message: String?,
        val details: List<FieldIssue>,                   // error.details[]
    ) : AppError
    data class Unexpected(val cause: Throwable?) : AppError
}

data class FieldIssue(val field: String, val issue: String)

enum class ApiErrorKind {
    VALIDATION, INVALID_CREDENTIALS, SESSION_EXPIRED, FORBIDDEN, NOT_FOUND, CONFLICT,
    PAYLOAD_TOO_LARGE, BUSINESS_RULE, RATE_LIMITED, SERVER, UNKNOWN
}
```

Kind derivation (code first, then status):

| Status | Code | Kind |
|--------|------|------|
| 400 | any | VALIDATION |
| 401 | `INVALID_CREDENTIALS` | INVALID_CREDENTIALS |
| 401 | `SESSION_EXPIRED`, `UNAUTHORIZED`, missing, unknown | SESSION_EXPIRED (on a public request with no readable code: INVALID_CREDENTIALS) |
| 403 | any | FORBIDDEN |
| 404 | any | NOT_FOUND (specific codes such as `PLANT_CARE_NOT_FOUND` stay available in `code`) |
| 409 | any | CONFLICT |
| 413 | any | PAYLOAD_TOO_LARGE |
| 422 | any | BUSINESS_RULE (`code` kept, for example `SPECIES_NOT_LINKED`) |
| 429 | any | RATE_LIMITED |
| 5xx | any | SERVER |
| other | any | UNKNOWN |

A body that cannot be parsed as an error envelope still yields the kind from the status. A malformed success body yields `Unexpected`.

### 6.3 PATCH body helper

```kotlin
val body = patchBody {
    set("name", "North field")   // {"name":"North field"}
    setNull("description")       // {"description":null}  -> clear (only where the contract allows)
    // "city" never mentioned     -> field omitted        -> unchanged
}
```

Retrofit `@PATCH` methods take `JsonObject`. Feature code must not build PATCH bodies from `@Serializable` data classes with nullable fields.

### 6.4 Session

```kotlin
interface SessionStore {
    suspend fun saveToken(token: String)
    suspend fun readToken(): String?
    suspend fun clear()
}
interface SessionEvents { val expired: SharedFlow<Unit> }
```

Public requests (no token) are marked with the Retrofit header `@Headers("X-Public: true")`; the interceptor removes that header before sending. Public endpoints in this version: `POST auth/login`, `POST users`, `POST auth/forgot-password`, `POST auth/reset-password`.

### 6.5 Chrome registry (initial)

| Destination | Toolbar | Back arrow | Bottom bar |
|-------------|---------|------------|------------|
| Splash, Welcome | no | - | no |
| Home, Crops, Alerts, Profile | yes | no | yes |
| anything else (default) | yes | yes | no |

Spec 003 adjusts the entry for Login (no toolbar).

## 7. Flows

**F-1 Authenticated request.** ViewModel -> repository -> Retrofit call inside `safeApiCall` -> `AuthInterceptor` adds the token -> response -> success maps to DTO, failure maps to `AppError`.

**F-2 Session expiry.** Authenticated response 401 (`SESSION_EXPIRED` or `UNAUTHORIZED`) -> interceptor clears the token and emits `expired` once -> `MainActivity` navigates to Welcome (back stack cleared) and shows the snackbar. Concurrent in-flight requests that also fail produce no second event.

**F-3 Wrong credentials.** Login request 401 `INVALID_CREDENTIALS` -> `AppError.Api(kind = INVALID_CREDENTIALS)` returned to the caller; no session event.

**F-4 Offline.** `IOException` -> `AppError.Network`. Screens decide between cached data plus snackbar and an error dialog (constitution C-DATA-05; presenters in spec 002).

## 8. Validation and error handling

- Token string is never empty when saved.
- `API_BASE_URL` must end with `/`; the build or container fails fast otherwise.
- No error path may log request bodies, passwords or tokens.

## 9. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-001-01 | `baseline-audit.md` exists and covers every item of FR-001-01, including the exact dependency versions chosen. | Manual review |
| AC-001-02 | `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` succeed on a clean checkout. | Command output |
| AC-001-03 | `namespace`, `applicationId`, `compileSdk`, `minSdk`, `targetSdk`, `versionCode`, `versionName` equal the constitution values. | Test or grep of the Gradle files |
| AC-001-04 | No version literal exists in module Gradle files; every dependency comes from the catalog; no dependency is unused. | Review plus dependency report |
| AC-001-05 | `AppError` mapping returns the expected kind for statuses 400, 401 (three codes), 403, 404, 409, 413, 422, 429, 500, 502, 503, a timeout, an unparsable error body and a malformed success body. | Unit tests (MockWebServer) |
| AC-001-06 | A `204` response through `safeApiCall` returns success without parsing a body. | Unit test |
| AC-001-07 | `AuthInterceptor` adds the header on authenticated calls and not on `X-Public` calls; the `X-Public` header never reaches the server. | Unit test |
| AC-001-08 | 401 `SESSION_EXPIRED` clears the token and emits exactly one event even with two concurrent failing requests; 401 `INVALID_CREDENTIALS` clears nothing and emits nothing. | Unit tests |
| AC-001-09 | `patchBody` produces: omitted field absent; `set` produces the value; `setNull` produces explicit `null`. | Unit test |
| AC-001-10 | JSON decoding ignores unknown keys and tolerates missing nullable fields. | Unit test |
| AC-001-11 | `SessionStore` round trip works; the stored DataStore value never equals the plaintext token; corrupted ciphertext results in `readToken() == null` and a cleared store. | Instrumented test |
| AC-001-12 | No `Level.BODY` appears anywhere; the release build contains no logging interceptor. | Grep plus unit test on the client factory |
| AC-001-13 | The merged release manifest declares no platform permission other than `INTERNET`, has `allowBackup=false` and cleartext disabled. Dependency-generated private signature permissions required by AndroidX internals are allowed. The debug build allows cleartext only to `10.0.2.2` and `localhost`. | Manifest merge report |
| AC-001-14 | The app launches into a placeholder host. The bottom bar is visible only on Home, Crops, Alerts and Profile; rotation keeps the selected tab; Back on a non-Home tab goes to Home; Back on Home exits. | Manual check on emulator |
| AC-001-15 | Triggering the session-expired event (test hook or fake) from a root tab navigates to Welcome with an empty back stack and shows "Session expired. Log in again." | Instrumented or manual test |
| AC-001-16 | Paging helper requests the next page 5 items before the end, stops at `total`, and restarts on filter change. | Unit tests |
| AC-001-17 | No user-visible string is hardcoded in layouts or Kotlin introduced by this spec. | Lint or grep |

## 10. Dependencies

- Upstream: constitution.
- Downstream: every other spec. 002 builds the design system on top of the shell; 003 consumes `SessionStore`, `SessionEvents`, `AppError`, `safeApiCall`.
- Backend: none required. Uses `SESSION_EXPIRED` when BD-03 is implemented; until then `UNAUTHORIZED` triggers the same flow.

## 11. References

- Constitution: `C-BASE-*`, `C-ARCH-*`, `C-NET-*`, `C-SEC-*`, `C-TEST-*`.
- API guide: sections 1, 2, 3, 9, 11 (transport, envelope, pagination, errors, client notes).
- UI Spec: sections 0.2, 3.1, 4.2, 7.3, 9.
- Course guide: sections "Fragments, estado y navegacion", "Capas de datos", "Corrutinas y red", "Gradle y calidad".
- Change registers: BD-03, UC-11, UC-14.

## 12. Open items

- `OI-09`: contents of the existing Android project are unknown to the spec author; T-001-01 resolves this and may require updating this spec.
- Exact library versions: chosen at implementation time.
