# 010 - Plant Management: Tasks

Commit format: `T-010-nn: summary`. Do not mark a task done without its evidence and commit reference.

## Tasks

- [ ] **T-010-01 [MOBILE] Add plant contracts and cache**. Add API DTOs, models, validation, mappings, Room cache/DAO, repository, and DI. Preserve legacy course tables. Depends on: specs 008 and 009. Done when: list/create/update/delete request and cache behavior have focused evidence.
- [ ] **T-010-02 [MOBILE] Build the Plants tab**. Add cache-backed paging, row/empty/error states, owner-gated add action, S13/S15 navigation, and refresh. Depends on: T-010-01. Done when: AC-010-01 and AC-010-02 have evidence.
- [ ] **T-010-03 [MOBILE] Implement add and edit forms**. Add validation, custom type entry, optional species picker, create/add-another, explicit PATCH nulls, and error mapping. Depends on: T-010-01, T-010-02. Done when: AC-010-03 to AC-010-09 have evidence.
- [ ] **T-010-04 [MOBILE] Implement plant details and actions**. Add S15 content, care component, species linking, owner-gated edit/delete, and crop-summary refresh. Depends on: T-010-03, spec 009. Done when: AC-010-10 to AC-010-13 have evidence.
- [ ] **T-010-05 [MOBILE] Close plant-management integration**. Wire S12 navigation/results and verify backend-compatible response handling. Depends on: T-010-02 to T-010-04. Done when: mobile acceptance evidence is recorded; BD-01/BD-04 backend verification remains separate.

## Acceptance evidence

Record focused automated evidence after all feature implementations; record device and backend evidence separately. Missing `plants[]` must produce a visible recoverable error after plant creation, never a crash.

Plants may be created without a selected species; the species field now says it is optional. Backend contract tests cover omission of `speciesId`. Android assemble, unit tests and Android-test compilation pass; the backend suite passes 27 tests. Device search and deployed-backend integration checks remain pending. Tasks remain unchecked until their required commit references and remaining evidence are recorded.

Thumbnail work: `PlantThumbnailMapperTest` verifies the API thumbnail survives Room mapping without replacing the full photo list. Backend thumbnail query/presenter tests pass; the updated Android build and unit tests pass. Five instrumented `AgroClimaDatabaseTest` tests pass on the connected device, including the Room 8-to-9 migration. Visual rendering checks remain pending.
