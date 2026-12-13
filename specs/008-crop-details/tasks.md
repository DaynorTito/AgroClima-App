# 008 - Crop Details: Tasks

Commit format: `T-008-nn: summary`. Do not mark a task done without its required evidence and commit reference.

## Tasks

- [ ] **T-008-01 [MOBILE] Add crop detail state and navigation contract**. Add Safe Args crop id/tab/dialog arguments, cache observation, refresh and one-shot state/events. Depends on: spec 007. Done when: AC-008-05 and AC-008-08 have tests.
- [ ] **T-008-02 [MOBILE] Build the S12 header and tab shell**. Render role, health, coordinates, description, plant/alert summary, map preview and the Plants/Forecast/Advice pager. Depends on: T-008-01. Done when: AC-008-01 to AC-008-04 have evidence.
- [ ] **T-008-03 [MOBILE] Implement crop actions and result handling**. Add owner-only edit/delete actions, delete confirmation, crop-created prompt, and refresh after edit. Depends on: T-008-01, spec 007. Done when: AC-008-06, AC-008-07 and AC-008-09 have evidence.
- [ ] **T-008-04 [MOBILE] Validate S12 refresh and close out**. Wire visible-tab refresh and complete manual rendering/navigation checks. Depends on: T-008-02, T-008-03. Done when: AC-008-01 to AC-008-10 have evidence.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-008-01 | Owner/member ViewModel/UI test and manual menu review. Pending. |
| AC-008-02 | Pending crop photos are now included in the hero carousel; manual light/dark photo and placeholder check remains pending. |
| AC-008-03 | Summary formatting unit test. Pending. |
| AC-008-04 | Pager navigation/rotation manual test. Pending. |
| AC-008-05 | Cached refresh/error ViewModel test. Pending. |
| AC-008-06 | Repository delete API test plus dialog/navigation test. Pending. |
| AC-008-07 | One-time prompt state and Add Plant navigation test. Pending. |
| AC-008-08 | 403/404 mapping and back-navigation test. Pending. |
| AC-008-09 | Edit result refresh manual test. Pending. |
| AC-008-10 | Visible tab refresh manual test. Pending. |

Contract integration fix: backend crop-detail responses now include the requesting user's role for both GET and update responses. The service regression test verifies Owner and Member roles; device integration remains pending.
