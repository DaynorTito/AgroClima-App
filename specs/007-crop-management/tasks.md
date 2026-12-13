# 007 - Crop Management: Tasks

Commit format: `T-007-nn: summary`. Do not mark a task done without its required evidence and commit reference.

## Tasks

- [ ] **T-007-01 [MOBILE] Add crop contracts, repositories and Room cache**. Add crop API DTOs, `CropRepository`, remote mappings, Room cache/draft persistence and a non-destructive migration that preserves legacy crop/plant rows. Depends on: specs 003 and 004. Done when: AC-007-01, AC-007-05, AC-007-06, AC-007-14 have automated evidence.
- [ ] **T-007-02 [MOBILE] Build the My Crops list**. Implement S09 search, sort, health filters, draft filter, cache-backed rows, paging, empty/error states and navigation entry points. Depends on: T-007-01. Done when: AC-007-01 to AC-007-06 have evidence.
- [ ] **T-007-03 [MOBILE] Build crop create and edit forms**. Implement S10/S11 validation, location result, create/update calls, draft persistence and spec 006 photo integration. Depends on: T-007-01, T-007-02, specs 004 and 006. Done when: AC-007-07 to AC-007-13 and AC-007-15 have evidence.
- [ ] **T-007-04 [MOBILE] Close out crop management integration**. Verify backend BD-01/BD-05, S12 handoff, device rendering and all manual checks. Depends on: T-007-02, T-007-03, spec 008. Done when: all AC-007 criteria have evidence; otherwise leave spec Draft and state exact blockers.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-007-01 | `CropRepositoryImplTest.listRequestUsesActiveFilterSortAndStoresServerSummary` verifies filter/sort query parameters. Paging reset on filter changes remains pending. |
| AC-007-02 | Paging/ViewModel unit test for threshold and `pagination.total`. Pending. |
| AC-007-03 | Crop rows map `thumbnailUrl` to Glide and the backend list query projects the earliest `crop_photos.url`. End-to-end thumbnail rendering remains pending: local Cloudinary credentials are absent, so the upload cannot create a photo row until configured. |
| AC-007-04 | Draft ViewModel and navigation/manual confirmation journey. Pending. |
| AC-007-05 | `CropRepositoryImplTest.failedRefreshKeepsCachedCrops` verifies failed refresh does not erase cached rows; airplane-mode UI check pending. |
| AC-007-06 | `CropRepositoryImplTest.defaultQueryPrunesOnlyAfterEveryPageHasLoaded` verifies full-page pruning behavior. |
| AC-007-07 | Crop form validation unit tests. Pending. |
| AC-007-08 | `CropRepositoryImplTest.createOmitsBlankDescriptionAndSendsPickedLocation` verifies request body; S12 navigation/dialog awaits spec 008. |
| AC-007-09 | API error mapping tests for 400, 409, network and 5xx. Pending. |
| AC-007-10 | Draft persistence/ViewModel tests and manual back-dialog check. Pending. |
| AC-007-11 | Manual default profile location, device location and map selection check. The connected device currently reports system Location disabled; recheck after enabling it. |
| AC-007-12 | `CropRepositoryImplTest.updateCropSendsExplicitNullWhenDescriptionIsCleared`; changed-only fields and location PUT tests remain pending. BD-01 integration unverified. |
| AC-007-13 | ViewModel error mapping tests for 403 and 404. Pending. |
| AC-007-14 | `CropRepositoryImplTest.deleteUsesDeletePlantsAndRemovesOnlyTheDeletedCropFromCache` verifies DELETE URL and removes matching cached plants and crop summary locally. |
| AC-007-15 | Manual rotation/process-recreation check for form and list state. Pending. |
| AC-007-16 | **[BACKEND]** Backend tests for BD-01 and BD-05; mobile integration pending. |

Device reproduction: opening S10 from the Crops screen now shows the New Crop form without a fatal exception. Saving, map interaction and rotation remain unverified.
