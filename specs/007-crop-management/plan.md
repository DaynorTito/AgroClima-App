# 007 - Crop Management: Implementation Plan

## Technical context

Implement S09-S11 with the existing XML, ViewBinding, Fragment, Navigation, manual DI and `StateFlow` patterns. Crop requests use the app-owned Retrofit client. Remote crop summaries and local drafts are persisted in Room; no demo/mock crops are shown by these screens.

The existing `CropEntity`/`crops` table belongs to the legacy course data path and has required fields that do not match the remote crop-summary contract. Preserve it and add a separate `CropCacheEntity` table rather than silently mixing remote data with legacy rows. Add a non-destructive Room migration and document this brownfield deviation in `docs/architecture/baseline-audit.md`.

BD-01 and BD-05 are Accepted but not verified in the backend. The reusable photo components from spec 006 are integrated into crop forms and details; new-crop photo selection must remain available.

## Implementation sequence

1. Add crop summary/detail and draft domain models, endpoint DTOs, API methods, repository interface/implementation and Room cache/draft tables.
2. Implement cache observation, filtered/sorted queries, pagination, default-query pruning, drafts and delete cleanup.
3. Implement S09 list/search/filter/sort/paging, online refresh and cached/empty/error states.
4. Implement S10/S11 forms, location picker result handling, draft prompts, create/update/delete requests, spec 006 photo staging and navigation results.
5. Map every AC to automated or manual evidence; record backend and downstream S12 integration as pending until their owners are implemented.

## Validation strategy

- Repository/API behavior: MockWebServer and hand-written DAOs for exact query/body semantics, error mapping, pagination and pruning.
- Persistence behavior: Room DAO tests for sorting/filtering/cache retention/drafts and the non-destructive migration.
- UI behavior: validator/ViewModel tests; manual navigation, map, rotation, offline, light and dark checks.
- Build checks: `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:compileDebugAndroidTestKotlin`.

## References and constraints

- `spec.md`, constitution `C-ARCH-*`, `C-DATA-*`, `C-NET-*`, `C-UI-*`, `C-TEST-*`.
- UI Spec S09-S11, sections 4.4-4.7 and 8; API guide section 5.
- Backend register BD-01, BD-05; D-07, D-08 and D-33; UI change log UC-05, UC-16, UC-18 and UC-22.
- Upstream specs 003 and 004; spec 008 owns the S12 destination reached after crop creation.
