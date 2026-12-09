---
title: AgroClima Constitution
version: 1.0.0
status: DRAFT (pending owner approval)
last_updated: 2026-12-08
applies_to: Android client, package com.example.agroclima
---

# AgroClima Constitution

This document defines the rules that every spec, plan, task and line of code in this repository must respect.
If a spec contradicts this constitution, the constitution wins until it is amended (see section 13).

Rule IDs (for example `C-NET-03`) are stable. Specs and tasks cite them instead of repeating them.

## 0. How an implementation agent must use this repository

Read, in this order, before starting ANY task:

1. This constitution.
2. `specs/<id>/spec.md`, `plan.md` and `tasks.md` of the spec that owns the task.
3. The documents listed in that spec's "References" section.
4. `docs/architecture/decision-log.md` (open items), `docs/api/backend-change-register.md`, `docs/ui/ui-spec-change-log.md`.

Precedence when documents disagree (highest first):

1. This constitution.
2. Approved specs.
3. Approved entries in the two change registers (they override the original documents until consolidation).
4. Original documents: `AgroClima API Client Integration Guide`, `AgroClima Mobile UI Specification`, `Guia tecnica para el proyecto final`.

If a conflict or ambiguity remains, STOP, write the question in `specs/<id>/open-questions.md` and continue only with tasks that are not affected. Never resolve it by guessing.

## 1. Project baseline

| ID | Rule |
|----|------|
| C-BASE-01 | The product is a native Android app written in Kotlin with Android Studio. The existing project is the starting point (brownfield). Do not recreate it. |
| C-BASE-02 | Fixed build values: `namespace = "com.example.agroclima"`, `applicationId = "com.example.agroclima"`, `compileSdk = 37`, `minSdk = 29`, `targetSdk = 36`, `versionCode = 1`, `versionName = "1.0"`. Changing any of them requires a decision-log entry with a technical justification. |
| C-BASE-03 | Everything is in English: specs, docs, comments, identifiers, commit messages and every user-visible string in the app. Strings live in `strings.xml` so Spanish localization can be added later. |
| C-BASE-04 | Brownfield rule: keep working existing code unless it violates this constitution. Record every deviation and every kept legacy item in `docs/architecture/baseline-audit.md`. Do not mass-rename or move files beyond what a task states. |
| C-BASE-05 | The backend is a separate repository. This repository only specifies and consumes its contract. Backend work is described in `docs/api/backend-change-register.md` and tagged `[BACKEND]` in tasks. |

## 2. Technology stack (locked)

Library versions are NOT fixed by this document. At implementation time, pin the latest stable versions in `gradle/libs.versions.toml` and record them in `baseline-audit.md`. Add a dependency only in the spec that first uses it.

| Concern | Choice | First used in |
|---------|--------|---------------|
| UI | XML layouts, ViewBinding, Fragments, Material 3 (`Theme.Material3.DayNight.NoActionBar` based). Jetpack Compose is NOT used. | 001 |
| Navigation | Navigation Component with Safe Args, single `MainActivity` | 001 |
| Architecture | MVVM. ViewModels expose `StateFlow`. Kotlin Coroutines and Flow. LiveData is not used. | 001 |
| Network | Retrofit + OkHttp + kotlinx.serialization | 001 |
| Local data | Room (KSP), Jetpack DataStore (Preferences) | first consumer spec |
| Secrets at rest | Android Keystore AES-GCM key, ciphertext stored in DataStore. `androidx.security:security-crypto` is deprecated and must not be used. | 001 |
| Background | WorkManager | 006 |
| Images | Glide | 006 / 007 |
| Maps | MapLibre Native Android with an OpenFreeMap style (no API key) | 004 |
| Push | Firebase Cloud Messaging | 016 (configuration pending) |
| Dependency injection | Manual `AppContainer` created in `Application`. No Hilt, no Dagger, no Koin. | 001 |
| Fonts / icons | Outfit (bundled in `res/font/`), Material Symbols as vector drawables | 002 |

## 3. Architecture

| ID | Rule |
|----|------|
| C-ARCH-01 | Layers and packages under `com.example.agroclima`: `ui` (Fragments, adapters, ViewModels, UI state), `domain/model` (plain Kotlin models shared by UI and data), `data` (`remote`, `local`, `repository`, `mapper`, `work`), `core` (result and error types, small utilities). |
| C-ARCH-02 | Dependency direction: `ui` -> `domain` and `data.repository` (interfaces); `data` -> `domain`. `data` never imports from `ui`. UI never imports DTOs, entities, Retrofit or Room classes. |
| C-ARCH-03 | Every data source is hidden behind a repository interface in `data/repository`. The implementation sits next to it and is the only code that knows DTOs, entities and DAOs. |
| C-ARCH-04 | Conversions DTO <-> Entity <-> domain model are plain functions in `data/mapper`, each with unit tests. |
| C-ARCH-05 | Fragments only render state and forward user actions. No business logic, no network, no database, no `viewModelScope` work in Fragments. |
| C-ARCH-06 | A ViewModel exposes one immutable `StateFlow<UiState>` per screen and one-shot events through a `Channel` exposed as `Flow`. ViewModels never hold View, Fragment, Activity or Context references. |
| C-ARCH-07 | Fragments collect flows with `viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED)`. |
| C-ARCH-08 | Dependencies are created once in `AppContainer` (held by the `Application`). ViewModels are built with factories that read from the container. Never create Retrofit, OkHttp, Room or DataStore instances inside a screen. |
| C-ARCH-09 | One `MainActivity` hosts a `NavHostFragment`. Root destinations (Home, Crops, Alerts, Profile) have the bottom bar and no back arrow. All other destinations are inner screens (back arrow, no bottom bar). Authentication screens have no bottom bar. |
| C-ARCH-10 | Results between screens use the previous back stack entry's `SavedStateHandle`. The key and payload type are declared by the spec that owns the result. |
| C-ARCH-11 | Cached remote data follows one pattern: the UI observes Room, the repository refreshes from the network into Room. The UI never alternates between two sources for the same data. |

## 4. UI and design

| ID | Rule |
|----|------|
| C-UI-01 | Colors, typography, spacing, shapes and icon sizes come from the theme and resources defined in spec 002. Never hardcode a color, a dimension or a text size in a layout or in Kotlin. |
| C-UI-02 | Light and dark palettes use the same resource names (`res/values` and `res/values-night`). Both must be checked on every screen. |
| C-UI-03 | Every user-visible string is a string resource. Content descriptions are required for icons and images that carry information. |
| C-UI-04 | Meaning is never conveyed by color alone: status always combines icon, text and color. |
| C-UI-05 | Touch targets are at least 48dp x 48dp. Text uses `sp` with a minimum of 12sp. |
| C-UI-06 | Lists use `RecyclerView` with `ListAdapter` and `DiffUtil`. Do not build rows by hand inside a static layout. |
| C-UI-07 | Every data screen implements the four states: loading, content, empty, error. Empty and error states are reusable views from spec 002. |
| C-UI-08 | Remote images load with Glide with a placeholder and an error drawable. When an entity has no photo, the default placeholder image is shown (crops and plants alike). |
| C-UI-09 | Forms validate on focus loss and on submit, show the message under the field, disable the primary action while invalid and show progress while a request is in flight. |
| C-UI-10 | Screens survive rotation and process recreation. State that must survive is held in the ViewModel or `SavedStateHandle`, never in an Activity or Fragment field used as storage. |
| C-UI-11 | Edge-to-edge is enabled and window insets are applied so content never hides behind system bars. |

## 5. Networking and data contract

| ID | Rule |
|----|------|
| C-NET-01 | The app talks only to the AgroClima backend, plus the map tile provider (and Firebase when spec 016 is active). UI code never calls any weather, species or geocoding API directly. |
| C-NET-02 | Base URL comes from `BuildConfig.API_BASE_URL`, ends with `/`, and is overridable from `local.properties`. Cleartext HTTP is allowed only in the debug build and only for local development hosts. |
| C-NET-03 | Success envelope is `{ "message", "error": null, "<resource>": ... }`. The resource property differs per operation: use one response DTO per endpoint. Never assume create, summary and detail responses share a schema. |
| C-NET-04 | Branch on HTTP status and `error.code`. Never branch on `message` text. Unknown codes are kept as raw strings and mapped by status. |
| C-NET-05 | `204 No Content` has no body and must not be parsed. |
| C-NET-06 | PATCH semantics: an omitted field means "leave unchanged"; an explicit JSON `null` means "clear" only where the contract says so (see BD-01 and the register). PATCH bodies are built with the helper from spec 001 so omitted and null are never confused. |
| C-NET-07 | `PUT /users/me/alert-preferences` resets omitted fields to defaults. Prefer `PATCH /users/me/alert-preferences` once BD-02 exists. |
| C-NET-08 | Pagination uses `page` and `limit` (1-100). Stop loading when loaded items reach `pagination.total`. Sorting uses `sort=field` or `sort=-field`. The `field:DESC` form is invalid. |
| C-NET-09 | Multipart uploads use the repeated field name `photos` and let OkHttp generate the `Content-Type` and boundary. |
| C-NET-10 | Dates are ISO 8601 UTC (`java.time.Instant`). Display uses the device locale and time zone. IDs are UUID strings. |
| C-NET-11 | Request bodies and `Authorization` headers are never logged. HTTP logging exists only in debug builds, never at `BODY` level, with `Authorization` redacted. |
| C-NET-12 | Weather attribution "Weather data by Open-Meteo.com" (link to open-meteo.com) is displayed wherever forecast data is shown. |

## 6. Persistence and offline

| ID | Rule |
|----|------|
| C-DATA-01 | One Room database, `AgroClimaDatabase`, created by the first spec that needs an entity. Schema export is enabled and the schema JSON is committed. |
| C-DATA-02 | Until the release-candidate freeze (spec 018) the schema may change without migrations, and developers clear app data when it does. After the freeze every schema change needs a version bump and an explicit migration. `fallbackToDestructiveMigration` is never used. |
| C-DATA-03 | DataStore (Preferences) is for small typed settings only. Keys are declared in one place with their defaults. |
| C-DATA-04 | DAOs expose `Flow` for reads and `suspend` functions for writes. |
| C-DATA-05 | Screens that show cached data display `Updated {time}`. If a refresh fails and cached data exists, show the snackbar "Could not refresh. Showing saved data." instead of a blocking error dialog. |
| C-DATA-06 | Logging out clears the token, DataStore session data and every Room table. |

## 7. Background work

| ID | Rule |
|----|------|
| C-BG-01 | WorkManager is used only for retryable, deferred operations: photo upload (006), preference sync (014), device token sync (016). Short work tied to a screen uses `viewModelScope`. |
| C-BG-02 | Workers use a network constraint, exponential backoff, unique work names and a maximum attempt count. |
| C-BG-03 | A Worker returns `Result.success`, `Result.retry` or `Result.failure` according to what actually happened. Non-retryable errors (for example HTTP 413 or 400) return `failure`. Workers are idempotent. |

## 8. Security

| ID | Rule |
|----|------|
| C-SEC-01 | The access token is encrypted with an Android Keystore AES-GCM key and stored only as ciphertext. It is never in plain `SharedPreferences` or plain DataStore. If decryption fails the token is discarded and the user is signed out. |
| C-SEC-02 | No passwords, tokens, API keys, `google-services.json` contents, service credentials or other secrets in Git, logs or crash text. Local configuration goes in `local.properties` or files listed in `.gitignore`. |
| C-SEC-03 | `android:allowBackup="false"`. Declare only the permissions the app really uses and request dangerous permissions at the moment of use. |
| C-SEC-04 | A `401` with code `INVALID_CREDENTIALS` is a wrong credential and must not sign the user out. A `401` with `SESSION_EXPIRED` or `UNAUTHORIZED` on an authenticated request ends the session (once) and sends the user to the Welcome screen. |
| C-SEC-05 | Login errors never reveal whether an account exists. |

## 9. Testing and definition of done

| ID | Rule |
|----|------|
| C-TEST-01 | Tests cover behavior, not templates: mappers, validators, ViewModels (with hand-written fakes and `kotlinx-coroutines-test`), repositories (MockWebServer and fake DAOs), DAOs (instrumented), and the key UI journeys. Prefer fakes over mocking libraries. |
| C-TEST-02 | Every acceptance criterion (`AC-...`) in a spec maps to at least one automated test or to a manual check written in that spec's `tasks.md`. |
| C-TEST-03 | A task is done only when: code compiles; its tests pass; `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` pass; light and dark themes are checked for UI work; strings are resources; no new warnings about unused or duplicated dependencies; the task checkbox in `tasks.md` is ticked with the commit reference. |
| C-TEST-04 | A spec is done only when all its acceptance criteria pass. Existing code is not "done" just because it exists. |
| C-TEST-05 | Before delivery: build, tests, navigation, light/dark, rotation, offline behavior and persistence after restart are verified (spec 018). |

## 10. Process rules for agents

| ID | Rule |
|----|------|
| C-PROC-01 | Work on one task at a time, in dependency order. Do not start a task whose dependencies are not done. |
| C-PROC-02 | Do not implement anything outside the owning spec's scope. Do not add features, screens or dependencies "while you are there". |
| C-PROC-03 | Do not implement against a contract whose status is NEW or MODIFY until you have read its entry in the backend change register. Code against the documented draft behind a repository interface and mark the integration check as pending until the backend entry is `Implemented`. |
| C-PROC-04 | One commit per task, message `T-<spec>-<nn>: <summary>`, in English. |
| C-PROC-05 | When a task changes behavior described elsewhere, update the affected spec and the change registers in the same commit. |
| C-PROC-06 | Never edit the original documents. Record differences in the change registers. |

## 11. Scope control

Priority tiers (details and schedule in `docs/architecture/decision-log.md`): P0 must ship, P1 should ship, P2 only if time remains.

Contract status vocabulary used in every spec:

| Tag | Meaning |
|-----|---------|
| `EXISTING` | In the API guide and available in the backend |
| `MODIFY` | Exists but needs a backend change (register entry `BD-xx`) |
| `NEW` | Does not exist; backend and app must both be built (register entry `BD-xx`) |
| `LOCAL` | Device only, no API call |
| `PENDING` | Needs a decision or external input (decision-log item `OI-xx`) |
| `FUTURE` | Documented only; no code and no dependency in this version |
| `OUT` | Not part of this version |

Out of scope in this version: account deletion, crop sharing in the client, independent plants (plants without a crop), `POST /plants` and `GET /plants`, polygons, plant identification from photos, marketplace, soil sensors, yield prediction, user editing of health, refresh tokens, backend geocoding search, AI recommendations, in-app limits editing.

## 12. Pitfalls from the course material that must not be copied

- Workers that always report failure or ignore results (the day 12 `SyncPostsWorker` never sets success).
- Empty `catch` blocks, ignored results, `!!` used to hide nullability.
- Credentials or keys in code, duplicated dependencies, hardcoded strings or colors.
- Implementing the same screen twice (XML and Compose). This project uses XML only.
- Cloning the day-by-day course folders as architecture.
- Destructive Room migration of user data.

## 13. Governance

- This constitution is amended only by a new entry in `docs/architecture/decision-log.md` that states the reason, the impact and the affected specs, followed by a version bump here.
- Open decisions are tracked as `OI-xx` items. A proposal is not a decision until it is marked Approved.
