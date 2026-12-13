# 013 - Home Dashboard: Tasks

Commit format: `T-013-nn: summary`. Do not mark a task done without its evidence and commit reference.

## Tasks

- [ ] **T-013-01 [MOBILE] Compose dashboard state**. Observe profile, user forecast, unseen alerts, and three recent crops; refresh sources concurrently and independently. Depends on: specs 007, 011, and 012. Done when: AC-013-01, AC-013-07, and AC-013-08 have evidence.
- [ ] **T-013-02 [MOBILE] Build S08 dashboard UI**. Add location, Today, Next days, Alerts, and My crops sections with cache/empty/error states and WeatherBlock reuse. Depends on: T-013-01. Done when: AC-013-02 to AC-013-06 have evidence.
- [ ] **T-013-03 [MOBILE] Wire navigation and lifecycle refresh**. Add shortcuts, first-entry/stale-return refresh, and preserve Day/Week and scroll state. Depends on: T-013-02. Done when: AC-013-05, AC-013-06, AC-013-09, and AC-013-10 have evidence.
- [ ] **T-013-04 [MOBILE] Validate Home integration**. Verify parallel refresh, offline cache, light/dark layout, navigation and accessibility. Depends on: T-013-01 to T-013-03. Done when: mobile acceptance evidence is recorded; backend status is not applicable.

## Acceptance evidence

Defer all automated test execution until feature implementation is complete. Record manual device checks separately; do not mark them complete without a device run.

The Today card now labels High and Low values and reuses labeled precipitation and humidity strings (UC-30). Build and unit tests pass; Home-specific navigation, rotation, offline cache and theme rendering remain unverified on device. Tasks remain unchecked until all acceptance evidence and their required commit references are recorded.
