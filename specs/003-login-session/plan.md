# 003 - Login and Session: Technical Plan

## 1. Components

```text
data/remote/api/AuthApi.kt            POST auth/login (@Headers X-Public)
data/remote/api/UserApi.kt            GET users/me   (more endpoints added by 013/015)
data/remote/dto/LoginRequestDto, LoginResponseDto, ProfileDto, UserEnvelopeDto
data/local/AgroClimaDatabase.kt       extend existing v1 to v2, exportSchema = true
data/local/db/entity/UserEntity.kt    data/local/db/dao/UserDao.kt
data/mapper/UserMapper.kt             DTO <-> Entity <-> domain
data/repository/AuthRepository.kt (+Impl)   login, logout, hasToken
data/repository/UserRepository.kt (+Impl)   observeProfile, refreshProfile
data/session/LocalDataCleaner.kt, LogoutHook.kt, PostLoginHook.kt, SessionHooks (registries)
core/FeatureFlags.kt
domain/model/UserProfile.kt
ui/auth/ SplashFragment+VM, WelcomeFragment, LoginFragment+VM
```

## 2. Decisions

| ID | Decision | Reason |
|----|----------|--------|
| D-003-1 | `SplashViewModel` runs the 1 s timer and the session check with `async` and waits for both. | Avoids flicker, keeps logic testable with a fake clock. |
| D-003-2 | Navigation uses actions with `popUpTo` on the graph start so Back never returns to Splash, Welcome or Login after entering Home. | AC-003-07. |
| D-003-3 | The login "arrival snackbar" is passed as a navigation argument consumed once and stored in `SavedStateHandle` as consumed. | AC-003-12. |
| D-003-4 | Hooks and cleaners are lists held by `AppContainer`; later specs append to them at container creation. | No cross-module imports. |
| D-003-5 | Cleaners run in a `try/catch` each, so one failure does not stop the rest; failures are logged without data. | AC-003-13. |
| D-003-6 | The cached profile is the source for Home and Profile; `refreshProfile()` is the only writer. | `C-ARCH-11`. |
| D-003-7 | Login form state keeps the password only in the ViewModel's in-memory state, never in `SavedStateHandle`. | AC-003-11. |
| D-003-8 | Extend the existing Room database to v2 with an explicit v1-to-v2 migration; retain existing crop and plant rows. | Owner approval D-43; C-DATA-01. |

## 3. Test strategy

ViewModel tests with fakes for `AuthRepository`, `UserRepository`, `SessionStore` and a controllable clock. Repository tests with MockWebServer for login and profile. DAO test (instrumented) for `UserEntity`. Cleaner registry test with a failing cleaner in the middle. Manual runs for navigation and back stack behavior.

## 4. Risks

| Risk | Mitigation |
|------|------------|
| Cached profile absent while offline at first start after reinstall | Home must tolerate a null profile (shows coordinates or nothing). |
| Back stack mistakes after login | Test AC-003-07 on a device early. |
| Identifier normalization differs from the backend (lowercase) | Send trimmed text; the backend normalizes. Do not alter case on the client. |
