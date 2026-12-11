# 009 - Species Catalog: Tasks

Commit format: `T-009-nn: summary`.

- [ ] **T-009-01 [BACKEND] Add species model and migration**. Add the `species` table and aliases/source/license fields. Depends on: 001. Done when: migration defines all BD-07 fields and is reversible.
- [ ] **T-009-02 [BACKEND] Seed the initial ten species**. Add an idempotent seed script/upsert. Depends on: T-009-01. Done when: all ten approved species exist, aliases are present, and unverified numeric fields are `null`.
- [ ] Evidence for T-009-02 remains deferred until final validation.
- [ ] **T-009-03 [BACKEND] Implement species search**. Add validator, repository, service/controller and `GET /api/v1/species/search`. Depends on: T-009-01, T-009-02. Done when: accent/case-insensitive search and pagination match BD-07.
- [ ] **T-009-04 [BACKEND] Implement plant species linking and care**. Validate `speciesId`, copy/clear environment requirements and add `GET /plants/{plantId}/care`. Depends on: T-009-01. Done when: BD-08 behavior is implemented.
- [ ] **T-009-05 [MOBILE] Add species and care contracts**. Add DTOs, domain models, API methods, mapper and `CareRepository`. Depends on: T-009-03, T-009-04. Done when: search and care responses map cleanly behind repositories.
- [ ] Evidence for T-009-05 remains deferred until final validation.
- [ ] **T-009-06 [MOBILE] Implement S16 search**. Add search fragment/ViewModel/layout/navigation result. Depends on: T-009-05. Done when: 400 ms debounce, 20-item paging and `picked_species` result are implemented.
- [ ] **T-009-07 [MOBILE] Implement care cache and CareSection**. Add Room cache, refresh/observe flow and reusable care UI. Depends on: T-009-05. Done when: all null range cases, source attribution and 422/404 states are rendered.
- [ ] **T-009-08 [BACKEND/MOBILE] Update Swagger and docs**. Update Swagger/API guide/register/spec status. Depends on: T-009-03, T-009-04. Done when: contracts and integration status are consistent.
- [ ] **T-009-09 [MOBILE] Close out spec**. Map all acceptance criteria and update status/README. Depends on: T-009-06, T-009-07, T-009-08. Deferred validation: end of implementation.

## Acceptance evidence

Tests and manual evidence deferred by owner instruction. Record evidence in this file at final validation.
