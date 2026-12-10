# 009 - Species Catalog: Tasks

Commit format: `T-009-nn: summary`. Do not mark a task done without its required evidence and commit reference.

## Tasks

- [x] **T-009-01 [MOBILE] Add species and care contracts with cache**. Add the domain models, endpoint DTOs/API methods, repository interface/implementation, care Room entity/DAO and cache invalidation method. Depends on: spec 003. Done when: DTO/mapper and repository behavior have focused evidence and the debug schema compiles. Evidence: `SpeciesMapperTest`, `SpeciesRepositoryImplTest`, schema v5 generation, and successful `assembleDebug`, `testDebugUnitTest`, and `compileDebugAndroidTestKotlin`. Commit: `T-009-01: add species and care contracts with cache`.
- [ ] **T-009-02 [MOBILE] Build the S16 species search**. Implementation is present: toolbar search, minimum-length guidance, 400 ms debounce, 20-item pagination, list/empty/error states and `PickedSpecies` result. Depends on: T-009-01. Done when: AC-009-06 behavior has unit and manual evidence; device verification is pending. Code commit: `T-009-02: implement S16 species search`.
- [ ] **T-009-03 [MOBILE] Build the reusable care section**. Implementation is present: care loading/content/error presentation, range formatting, source attribution, cache timestamp and search-species callback. Depends on: T-009-01. Done when: AC-009-07 to AC-009-09 have focused evidence; device verification and S15 integration are pending. Code commit: `T-009-03: add reusable plant care section`.
- [ ] **T-009-04 [MOBILE] Integrate species selection and care with S15**. Wire the result into plant create/edit/detail and invalidate cached care when the species link changes. Depends on: spec 010. Done when: AC-009-08 and the S15 journeys pass.
- [ ] **T-009-05 [BACKEND] Implement BD-07 and BD-08**. Implement the catalog, search, care endpoint and linking behavior in the backend repository; use only reviewed, cited seed values. Done when: AC-009-01 to AC-009-05 pass in the backend repository and OI-10 is resolved.
- [ ] **T-009-06 [MOBILE] Verify backend integration and close out**. Verify attribution, backend errors, cache behavior, navigation, light/dark rendering and device behavior; update spec status only when all acceptance criteria have evidence. Depends on: T-009-02 to T-009-05. Done when: every AC-009-xx is verified and the spec status is Implemented.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-009-01 | Backend seed test and owner data review. Pending BD-07/OI-10. |
| AC-009-02 | Backend search tests. Pending BD-07. |
| AC-009-03 | Backend linking tests. Pending BD-08. |
| AC-009-04 | Backend care endpoint access/error tests. Pending BD-08. |
| AC-009-05 | Backend alert-engine test with stubbed forecast. Pending BD-08. |
| AC-009-06 | `SpeciesSearchViewModelTest` covers minimum length, 400 ms debounce and paging. S16 keyboard, empty/error rendering and picked-result back-stack check pending on device. |
| AC-009-07 | `PlantCareViewModel` tests cover cached network fallback, `SPECIES_NOT_LINKED` and source-only no-data; `CareRangePresentationTest` covers both/one/no bounds; `SpeciesMapperTest` verifies null fields survive cache mapping. Care rendering and light/dark check pending on device. |
| AC-009-08 | `SpeciesRepositoryImplTest.careRefreshStoresTheResponseAndClearRemovesOnlyThatPlantsCache` verifies cache refresh and removal. Automatic invalidation when a species link changes is pending spec 010 integration. |
| AC-009-09 | Component renders `Source: {source}` for available care data. S15 attribution check pending spec 010 integration and device review. |

Implementation note: S16 and the reusable care component are implemented, but their UI verification remains pending because no Android device is attached. Do not mark T-009-02, T-009-03 or the spec complete until the manual checks and downstream integration are verified.
