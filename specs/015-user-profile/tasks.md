# 015 - User Profile: Tasks

Commit format: `T-015-nn: summary`. Do not mark a task done without its required evidence and commit reference.

## Tasks

- [ ] **T-015-01 [MOBILE] Build the cached Profile screen**. Implement S19, refresh behavior, map preview, shared alert preference switch and navigation rows. Depends on: specs 003, 004 and 014. Done when: AC-015-01 to AC-015-03 have evidence.
- [ ] **T-015-02 [MOBILE] Edit profile and change password**. Add form validation, changed-fields PATCH behavior, password update flow and safe error mapping. Depends on: T-015-01. Done when: AC-015-04 to AC-015-08 and AC-015-11 have evidence.
- [ ] **T-015-03 [MOBILE] Save profile location and confirm logout**. Integrate `PROFILE_CHANGE`, cached profile updates and logout navigation. Depends on: T-015-01 and specs 003/004. Done when: AC-015-09 and AC-015-10 have evidence; forecast invalidation remains pending until spec 011 exists.
- [ ] **T-015-04 [BACKEND/MOBILE] Verify BD-01 and close out Profile**. Verify null-clearing behavior and finish device/manual checks; do not mark the spec complete while forecast invalidation is unavailable. Depends on: T-015-02, T-015-03, BD-01 and spec 011. Done when: AC-015-01 to AC-015-13 have evidence.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-015-01 | Manual screen review and navigation check. Pending. |
| AC-015-02 | Offline/cache and failed-refresh snackbar checks. Pending. |
| AC-015-03 | Shared repository state is used by Profile and Settings; screen journey check pending. |
| AC-015-04 | `ProfileFormValidationTest`: required name limits and 101-character city/country rejection. |
| AC-015-05 | `UserRepositoryProfileUpdateTest`: only changed field sent; explicit JSON null for cleared city. |
| AC-015-06 | Password form validation tests and manual UI check. |
| AC-015-07 | Error-code mapping and session-flow tests; manual journey pending. |
| AC-015-08 | Password success navigation/token-preservation journey. Pending. |
| AC-015-09 | `UserRepositoryProfileUpdateTest`: location PUT and cached profile update. Forecast-cache invalidation is blocked until spec 011 cache exists; remaining UI/error checks pending. |
| AC-015-10 | Logout confirmation, local cleanup and cleared navigation back stack. Instrumented/manual verification pending. |
| AC-015-11 | Source review confirms password fields are excluded from saved state and logs. |
| AC-015-12 | **[BACKEND]** Backend tests for BD-01 and mobile integration pending. |
| AC-015-13 | Manual light/dark check for Profile, Edit Profile, Change Password and Location Picker. Pending. |
