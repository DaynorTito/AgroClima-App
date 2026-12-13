# 011 - Weather Forecast: Tasks

Commit format: `T-011-nn: summary`. Do not mark a task done without its evidence and commit reference.

## Tasks

- [ ] **T-011-01 [MOBILE] Add forecast data and cache**. Implement user/crop Retrofit calls, DTO/domain mappings, Room cache, repository observation, refresh, and invalidation. Depends on: spec 008. Done when: AC-011-01 and AC-011-08 have evidence.
- [ ] **T-011-02 [MOBILE] Build reusable WeatherBlock**. Implement Day/Week state, locale/date/number formatting, optional weather-code mapping, attribution, and update time. Depends on: T-011-01. Done when: AC-011-02 to AC-011-05 have evidence.
- [ ] **T-011-03 [MOBILE] Integrate the crop Forecast tab**. Add crop-scope refresh, offline/error states, retry, and 403/404 handling to S12. Depends on: T-011-02. Done when: AC-011-06 and AC-011-07 have evidence.
- [ ] **T-011-04 [MOBILE] Expose Home and invalidation hooks**. Expose user-scope block state for S08 and connect location changes to scope invalidation. Depends on: T-011-01 to T-011-03. Done when: AC-011-08 to AC-011-09 have evidence.

## Acceptance evidence

Defer tests until all requested modules are implemented; then record focused repository, formatting, and ViewModel evidence plus available device checks. Treat absent `weatherCode` as supported.

Weather rows now identify Temperature Min/Max, precipitation amount/chance, and humidity in text as well as icons (UC-30). Build and unit tests pass; attribution interaction, offline behavior and light/dark rendering remain unverified on device. Tasks remain unchecked until all acceptance evidence and their required commit references are recorded.
