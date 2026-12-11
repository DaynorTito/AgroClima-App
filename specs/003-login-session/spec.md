---
id: 003
name: login-session
status: Implemented
priority: P0
type: Mobile only (EXISTING endpoints; BD-03 consumed when available)
depends_on: [001]
prerequisite_tasks: [T-002-01, T-002-02, T-002-03]
screens: [S01 Splash, S02 Welcome, S03 Login]
backend_entries: [BD-03 optional]
---

# 003 - Login and Session

## 1. Objective

Decide the start destination from the stored session, let the user enter the app through Welcome and Login, and own the session life cycle (login, restore, logout) plus the local data cleanup that goes with it. This spec also creates the Room database (first entity: cached user profile).

## 2. Scope

In: S01, S02, S03; `AuthRepository` (login, logout, restore); `UserRepository` (fetch and cache own profile); `AgroClimaDatabase` with `UserEntity`; local-data cleaner registry; feature flags; post-login and logout hooks.

Out: registration (005), password recovery screens (017), profile editing and the Logout menu row (015), push registration (016, plugs into the hooks).

## 3. Actors and preconditions

Actor: farmer (anonymous or returning). Preconditions: spec 001 and design-system foundation tasks T-002-01 through T-002-03. Login-specific validation, progress and error presentation are implemented in this spec; remaining shared design-system helpers do not block the authentication flow.

## 4. Contracts

| Call | Status | Request | Success | Errors handled here |
|------|--------|---------|---------|---------------------|
| `POST auth/login` (public) | EXISTING | `{ usernameEmail, password }` | `200 { user:{id,usernameEmail}, token }` | 400 VALIDATION, 401 INVALID_CREDENTIALS, 429 RATE_LIMITED, 5xx, network |
| `GET users/me` | EXISTING | none | `200 { user: Profile }` | 401 (session), network |

`Profile`: `id, firstName, lastName, usernameEmail, alerts, locationLatitude, locationLongitude, city|null, country|null, createdAt`.

Domain model `UserProfile` mirrors it. Room `UserEntity` stores the same fields plus `fetchedAt`.

## 5. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-003-01 | **Splash (S01)**: centered logo (96dp), "AgroClima" (Display), slogan "Weather alerts and care for your crops", progress indicator at the bottom. Minimum display time 1 second. |
| FR-003-02 | Session check: no stored token -> Welcome. Token present -> `GET users/me`. Success -> cache profile, go to Home (back stack cleared). 401 (`SESSION_EXPIRED` or `UNAUTHORIZED`) -> token cleared, go to Welcome with snackbar "Session expired. Log in again.". Network failure or 5xx with a stored token -> go to Home using cached data; the user is NOT logged out. |
| FR-003-03 | **Welcome (S02)**: logo, title, slogan, filled button "Log in" (opens Login), outlined button "Sign up" (opens the registration flow, spec 005). No toolbar. Back exits the app. |
| FR-003-04 | **Login (S03)** layout: Headline "Log in", logo 96dp, email-or-username field (`textEmailAddress`, no auto-capitalization), password field (visibility toggle), text button "Forgot password?" (only when `FeatureFlags.PASSWORD_RECOVERY` is true), filled button "Log in", text "Don't have an account? Sign up". No toolbar. |
| FR-003-05 | Validation: both fields non-empty (after trimming the identifier; the password is not trimmed). The Log in button is enabled only when both are non-empty and is disabled with inline progress while the request is in flight. |
| FR-003-06 | Login action: `POST auth/login`; on success store the token through `SessionStore`, run registered `PostLoginHook`s, go to Home with the back stack cleared. |
| FR-003-07 | Login errors: 400 -> field errors from `details`; 401 INVALID_CREDENTIALS -> one generic message below the form "Incorrect credentials" (never reveals whether the account exists); 429 -> snackbar "Too many requests. Try again later."; network or 5xx -> D-ERROR; the typed values are kept. |
| FR-003-08 | Arriving from registration, the identifier is prefilled and the snackbar "Account created. Log in to continue." is shown once. |
| FR-003-09 | `AuthRepository.logout()`: runs `LogoutHook`s (best effort), clears the token, runs every registered `LocalDataCleaner`, cancels unique WorkManager work registered by cleaners, and returns. The caller then navigates to Welcome with the back stack cleared. |
| FR-003-10 | `LocalDataCleaner` registry in `AppContainer`. 003 registers: Room (`clearAllTables`) and DataStore (clear every key except `theme_mode`). Later specs register their own cleaners (for example 006 pending photo files). |
| FR-003-11 | `UserRepository`: `observeProfile(): Flow<UserProfile?>` (from Room) and `refreshProfile(): AppResult<Unit>` (GET and upsert). Used by 013, 015 and the session check. |
| FR-003-12 | Extend the existing `AgroClimaDatabase` v1 with `UserEntity` as schema v2, export the schema, and migrate v1 to v2 without deleting crop or plant data. |
| FR-003-13 | `FeatureFlags` (`core/FeatureFlags.kt`): `PASSWORD_RECOVERY = false`, `PUSH = false`. Specs 017 and 016 switch them on. |
| FR-003-14 | `ChromeConfig` entries: Splash, Welcome, Login without toolbar and without bottom bar. |

## 6. Flows

**Start:** Splash -> (token?) -> `GET users/me` -> Home | Welcome. The 1-second minimum and the network call run concurrently; navigation waits for both.

**Login:** Welcome/Login form -> valid -> request -> token stored -> hooks -> Home.

**Logout:** caller (015) -> `logout()` -> Welcome.

## 7. Strings (English)

`splash_slogan` "Weather alerts and care for your crops"; `welcome_log_in` "Log in"; `welcome_sign_up` "Sign up"; `login_title` "Log in"; `login_identifier_label` "Email or username *"; `login_password_label` "Password *"; `login_forgot_password` "Forgot password?"; `login_no_account` "Don't have an account?"; `login_error_credentials` "Incorrect credentials"; `msg_account_created` "Account created. Log in to continue."

## 8. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-003-01 | With no token, Splash shows for at least 1 s and then Welcome opens. | Unit test (ViewModel, fake clock) plus manual |
| AC-003-02 | With a valid token and a 200 profile, Home opens, the profile is stored in Room and Back from Home exits the app. | Unit plus manual |
| AC-003-03 | With a token and 401 `SESSION_EXPIRED` (and with `UNAUTHORIZED`), the token is cleared, Welcome opens and "Session expired. Log in again." is shown. | Unit |
| AC-003-04 | With a token and no network (or a 503), Home opens, the token is kept and nothing is cleared. | Unit |
| AC-003-05 | Welcome buttons open Login and the registration flow; Back on Welcome exits the app. | Manual |
| AC-003-06 | The Log in button is disabled until both fields are non-empty; empty password with spaces counts as non-empty; identifier is trimmed before sending. | Unit |
| AC-003-07 | A successful login stores the token encrypted, opens Home and Back does not return to Login or Welcome. | Unit plus manual |
| AC-003-08 | 401 INVALID_CREDENTIALS shows "Incorrect credentials" below the form, keeps the typed values, does not clear any session and does not emit a session-expired event. | Unit |
| AC-003-09 | 400 maps details to fields; 429 shows the snackbar; network and 5xx show D-ERROR. | Unit |
| AC-003-10 | Tapping Log in repeatedly sends exactly one request. | Unit |
| AC-003-11 | The password is never written to saved state, logs or storage; it survives rotation only inside the ViewModel and is empty after process death. | Code review plus unit |
| AC-003-12 | From registration, the identifier is prefilled and the snackbar appears once (not again after rotation). | Unit plus manual |
| AC-003-13 | `logout()` clears the token, every Room table and DataStore except `theme_mode`, and invokes every registered hook and cleaner even if one of them fails. | Unit plus instrumented |
| AC-003-14 | "Forgot password?" is hidden when `PASSWORD_RECOVERY` is false and visible when true. | Unit |
| AC-003-15 | The committed Room schema JSON for version 2 contains `UserEntity`, and migration from the existing v1 schema preserves crop and plant rows. | Schema and migration check |
| AC-003-16 | Splash, Welcome and Login show no toolbar and no bottom bar in light and dark. | Manual |

## 9. Dependencies and references

Upstream: 001 and T-002-01 through T-002-03. Downstream: every authenticated spec; 005 (Login prefill), 015 (logout), 016 (hooks), 017 (flag).
References: UI Spec S01-S03, sections 4.7, 7.3, 9; API guide section 4 (`/auth/login`, `/users/me`); constitution `C-SEC-04`, `C-SEC-05`, `C-DATA-06`; change log UC-11, UC-14, UC-26.
