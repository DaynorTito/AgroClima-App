# 014 - App Settings: Tasks

Commit format: `T-014-nn: summary`. Do not mark a task done without its required evidence and commit reference.

## Tasks

- [ ] **T-014-01 [MOBILE] Store and apply theme preferences**. Add the typed theme preference and bounded startup application. Depends on: spec 002 theme; spec 003 DataStore/container. Done when: AC-014-01, AC-014-02 and AC-014-10 have evidence.
- [ ] **T-014-02 [MOBILE] Persist and synchronize alert preferences**. Implement local-first state, remote refresh, PATCH, worker retry policy and logout cleanup. Depends on: T-014-01, BD-02 contract review. Done when: AC-014-03 to AC-014-07 and AC-014-10 have evidence.
- [ ] **T-014-03 [MOBILE] Build the Settings screen**. Implement theme choice, alert switch, app version and data-source attributions using English resources. Depends on: T-014-01, T-014-02. Done when: AC-014-08, AC-014-09 and AC-014-12 have evidence.
- [ ] **T-014-04 [BACKEND/MOBILE] Verify BD-02 and close out Settings**. Verify the backend contract and complete manual/device checks before updating spec status. Depends on: T-014-02, T-014-03. Done when: AC-014-01 to AC-014-12 have evidence and BD-02 is verified.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-014-01 | Manual/instrumented: choose all modes, restart, and confirm system mode follows device setting. Pending. |
| AC-014-02 | Manual startup flash check and bounded-read fallback test. Pending. |
| AC-014-03 | `AlertPreferencesRepositoryImplTest`: PATCH body contains only `alerts`; dirty flag clears on success. |
| AC-014-04 | `AlertPreferencesRepositoryImplTest`: failed PATCH retains local value and dirty state. ViewModel enqueue/snackbar journey remains to verify. |
| AC-014-05 | `PreferenceSyncDecisionTest` and worker/repository tests; confirm every HTTP branch and attempt limit. |
| AC-014-06 | WorkManager unique-work scheduling and app-start resume. Instrumented/manual verification pending. |
| AC-014-07 | `AlertPreferencesRepositoryImplTest`: clean remote refresh and dirty local precedence. |
| AC-014-08 | Source review: hidden alert options are not present in the Settings screen. |
| AC-014-09 | Manual check of BuildConfig version and all three attribution strings. Pending. |
| AC-014-10 | Logout DataStore cleanup and WorkManager cancellation while preserving theme. Instrumented verification pending. |
| AC-014-11 | **[BACKEND]** Backend tests for BD-02; mobile backend integration pending. |
| AC-014-12 | Manual light/dark rendering and 56dp row-height check. Pending. |
