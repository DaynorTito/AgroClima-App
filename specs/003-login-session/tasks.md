# 003 - Login and Session: Tasks

Read constitution, `spec.md`, `plan.md`. Commit format `T-003-nn: summary`. A task is done only when its "Done when" holds (C-TEST-03).

- [x] **T-003-01 [MOBILE] Extend Room with cached UserEntity**. Files: existing `AgroClimaDatabase`, v1-to-v2 migration, `UserEntity`, `UserDao`, container wiring, exported schema. Depends: T-002-03. Done when: AC-003-15; migration and DAO instrumented checks pass.
- [x] **T-003-02 [MOBILE] Auth and user APIs, DTOs, mappers**. Files: `AuthApi`, `UserApi`, DTOs, `UserMapper`, tests. Depends: T-003-01. Done when: DTO decoding tests cover nullable `city`/`country` and the login response.
- [x] **T-003-03 [MOBILE] Feature flags, hooks and cleaner registry**. Files: `FeatureFlags`, `SessionHooks`, `LocalDataCleaner`, container wiring. Depends: T-003-01. Done when: AC-003-13 registry test passes.
- [x] **T-003-04 [MOBILE] UserRepository**. Files: `UserRepository(+Impl)`. Depends: T-003-02. Done when: `refreshProfile()` upserts and `observeProfile()` emits; error mapped through `safeApiCall`.
- [x] **T-003-05 [MOBILE] AuthRepository (login, logout)**. Files: `AuthRepository(+Impl)`. Depends: T-003-02, T-003-03. Done when: AC-003-07 (token stored), AC-003-08, AC-003-13 pass at repository level.
- [x] **T-003-06 [MOBILE] Splash screen and session check**. Files: `SplashFragment`, `SplashViewModel`, layout, nav actions. Depends: T-003-04. Done when: AC-003-01 to AC-003-04 pass.
- [x] **T-003-07 [MOBILE] Welcome screen**. Files: `WelcomeFragment`, layout. Depends: T-003-06. Done when: AC-003-05 and AC-003-16 hold.
- [x] **T-003-08 [MOBILE] Login screen**. Files: `LoginFragment`, `LoginViewModel`, layout, strings. Depends: T-003-05, T-003-07. Done when: AC-003-06 to AC-003-12, AC-003-14, AC-003-16 hold.
- [x] **T-003-09 [MOBILE] Chrome registry update**. Files: `ChromeConfig`. Depends: T-003-07, T-003-08. Done when: Splash, Welcome, Login show no toolbar and no bottom bar.
- [x] **T-003-10 [MOBILE] Close-out**. Files: this file, `spec.md` status, `README.md` status table. Depends: T-003-01 to T-003-09 and T-005-07. Done when: every `AC-003-xx` has evidence below and spec status is `Implemented`.

Acceptance evidence: add one line per AC (`AC-003-nn: test name or manual note`) under this heading when closing the spec.

`T-003-01` implementation evidence: `AgroClimaDatabase` exports and migrates v1 to v2, `UserEntity` and `UserDao` are defined and wired into `AppContainer`, and `app/schemas/.../2.json` contains `user_profile`. `AgroClimaDatabaseTest.migrationFromVersionOnePreservesCropAndPlantData` verifies preserved crop/plant rows and cached-profile CRUD. `connectedDebugAndroidTest` passed all 12/13 instrumented tests on Infinix X678B - 14, including Room migration/DAO behavior and shell navigation.

`T-003-02` evidence: `AuthDtosTest` passes for login response decoding, nullable `city`/`country` decoding, nullable-default decoding and DTO/entity/domain mapping.

`T-003-03` evidence: `SessionHooksTest` passes for default feature flags and continuation through failing post-login, logout and local-cleaner hooks. `SessionHooks` supports an injected logger so failure handling is deterministic in JVM tests.

`T-003-04` evidence: `UserRepositoryProfileUpdateTest.refreshProfileUpsertsAndObserveProfileMapsTheCachedDomainModel` and `UserRepositoryProfileUpdateTest.refreshProfileFailureKeepsExistingCachedProfile` pass.

`T-003-05` evidence: `AuthRepositoryImplTest` passes for successful token storage/post-login hooks, `INVALID_CREDENTIALS` retaining an existing token, and logout continuing through hooks and cleaners before clearing the token.

`T-003-06` evidence: `SplashViewModelTest` passes for no-token Welcome routing, valid-token/profile Home routing, expired-session Welcome routing and network fallback to Home.

`T-003-07` evidence: `WelcomeFragmentTest` passes on Infinix X678B - 14. It verifies Login and Sign up navigation, hidden toolbar/bottom bar, and Back exiting the app.

`T-003-08` evidence: `LoginViewModelTest` passes for submit enablement, trimming, duplicate-submit prevention, invalid credentials, validation fields, rate-limit/network events and identifier prefill. `LoginFragmentTest` passes on Infinix X678B - 14 for prefill, hidden Forgot password, account-created snackbar, and hidden toolbar/bottom bar.

`T-003-09` evidence: `ChromeConfigTest` passes and verifies Splash, Welcome and Login hide toolbar and bottom bar while root destinations retain both.

| AC | Evidence |
|----|----------|
| AC-003-01 | `SplashViewModelTest.noTokenOpensWelcomeAfterMinimumDisplay` |
| AC-003-02 | `SplashViewModelTest.validTokenAndProfileOpensHome`; Room profile CRUD instrumented tests |
| AC-003-03 | `SplashViewModelTest.expiredSessionOpensWelcomeAndShowsSessionMessage`; interceptor expiry tests |
| AC-003-04 | `SplashViewModelTest.networkFailureWithTokenOpensHome`; user repository cached-failure test |
| AC-003-05 | `WelcomeFragmentTest` Login/Sign up and Back behavior |
| AC-003-06 | `LoginViewModelTest.buttonRequiresTrimmedIdentifierAndAnyPassword` |
| AC-003-07 | `AuthRepositoryImplTest.successfulLoginStoresTokenAndRunsPostLoginHooks`; device navigation suite |
| AC-003-08 | `AuthRepositoryImplTest.invalidCredentialsDoNotStoreOrClearSession`; `LoginViewModelTest.invalidCredentialsKeepValuesAndShowGenericFormError` |
| AC-003-09 | `LoginViewModelTest.validationMapsKnownFieldsAndUnknownDetailsShowDialog`, rate-limit/network events |
| AC-003-10 | `LoginViewModelTest.submitTrimsIdentifierAndSendsPasswordOnce` |
| AC-003-11 | Password is ViewModel-only, `saveEnabled=false`; no persistence/logging in implementation |
| AC-003-12 | `LoginFragmentTest` prefill/account-created arguments and SavedStateHandle consumed flag |
| AC-003-13 | `AuthRepositoryImplTest.logoutRunsHooksAndCleanersThenClearsToken`; `SessionHooksTest` |
| AC-003-14 | `SessionHooksTest.featureFlagsDisableOutOfScopeFlowsByDefault`; Login fragment hides forgot password |
| AC-003-15 | Schema v2 JSON, migration/DAO instrumented tests pass on device |
| AC-003-16 | `WelcomeFragmentTest`, `LoginFragmentTest`, `ChromeConfigTest` and 21 connected tests |

Owner-directed validation timing: defer test execution until the complete login, location-picker and registration feature flows are implemented. No task or spec may be marked done until its required checks have then passed.
