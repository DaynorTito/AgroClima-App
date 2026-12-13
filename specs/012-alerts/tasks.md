# 012 - Alerts: Tasks

Commit format: `T-012-nn: summary`. Do not mark a task done without its evidence and commit reference.

## Tasks

- [ ] **T-012-01 [MOBILE] Add alert data and offline repository**. Implement crop-alert aggregation using the existing endpoint, Room cache/seen state, refresh replacement, mapping, and housekeeping. Depends on: specs 008, 009, and 010. Done when: AC-012-01 to AC-012-04 and AC-012-11 have evidence.
- [ ] **T-012-02 [MOBILE] Build S17 alerts list**. Add All/Unseen filtering, refresh, cache/error/empty states, row navigation, and mark-seen behavior. Depends on: T-012-01. Done when: AC-012-05, AC-012-06, and AC-012-10 have evidence.
- [ ] **T-012-03 [MOBILE] Build S18 alert details**. Render all contracted fields, missing-alert refresh/error behavior, and crop navigation. Depends on: T-012-01, T-012-02. Done when: AC-012-08 has evidence.
- [ ] **T-012-04 [MOBILE] Integrate Advice tab and badge**. Add crop-filtered Advice rows and live unseen badge; clear local data on logout. Depends on: T-012-02, T-012-03. Done when: AC-012-07 and AC-012-09 have evidence.
- [ ] **T-012-05 [BACKEND] Verify aggregate contract**. Verify BD-09 implementation in the backend repository or keep the documented mobile fallback and mark backend integration pending. Done when: AC-012-12 has backend evidence; this mobile task does not edit backend code.

## Acceptance evidence

Record tests after all requested implementations. Existing service lacks `GET /alerts`, so do not mark BD-09 or AC-012-12 complete based on the client fallback.
