# 014 - App Settings: Implementation Plan

## Technical context

Implement S22 with XML, ViewBinding, Fragments, a `StateFlow` ViewModel and the existing app container. Store the theme and alert-sync state in Preferences DataStore. Keep alert preference API access behind `AlertPreferencesRepository`; use the shared `PreferenceSyncWorker` only for retryable deferred synchronization.

The `PATCH /users/me/alert-preferences` contract is BD-02 and is Accepted, not yet verified against the backend. Do not treat mobile compilation as backend integration evidence.

## Implementation sequence

1. Add typed preference keys and repositories for theme and alert settings.
2. Apply the saved theme during `Application` startup with the specified 200 ms bound and resume pending preference work.
3. Implement alert refresh, local-first switch updates, PATCH synchronization and unique constrained WorkManager retries.
4. Implement S22 theme selection, alerts switch, app version and attribution dialog using string and theme resources.
5. Preserve `theme_mode` while logout cleanup removes session-scoped alert preferences and cancels pending sync.
6. Map each acceptance criterion to automated or manual evidence before changing the spec status.

## Validation strategy

- Repository/API behavior: MockWebServer tests for request body, local dirty state, refresh precedence and error outcomes.
- Retry policy: unit tests for worker decisions and retry limits.
- Build checks: `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:compileDebugAndroidTestKotlin`.
- Manual checks still required: theme before first draw and after restart, light/dark rendering, switch permission hook, attribution content, logout persistence, and worker scheduling with WorkManager.

## References and constraints

- `spec.md`, constitution rules `C-DATA-03`, `C-BG-*`, `C-UI-*`, `C-TEST-*`.
- UI Spec S22, section 7.2; API guide section 4; backend register BD-02.
- Decision log D-09, D-13 and D-20; UI change log UC-17.
- Upstream specs 002 and 003; downstream spec 015 consumes the same alert repository.
