# 006 - Photos: Tasks

Read the constitution, `spec.md`, and `plan.md` before implementation. Commit format: `T-006-nn: summary`.

## Tasks

- [x] **T-006-01 [MOBILE] Add photo persistence and contracts**. Add `PendingUploadEntity`, DAO, database migration, photo domain/API DTOs and `PhotoRepository`. Depends on: T-001-12, T-002-03, T-003-01. Done when: Room persistence and contract/mapper tests pass for pending and uploaded photos.
- [ ] **T-006-02 [MOBILE] Implement image selection and preparation**. Add `FileProvider`, camera launch, Photo Picker selection, EXIF-orientation correction, downsampling, JPEG conversion and 5 MiB size enforcement. Depends on: T-006-01. Done when: AC-006-01, AC-006-02 and AC-006-03 pass.
- [ ] **T-006-03 [MOBILE] Build shared photo components**. Add `PhotoPickerRow`, `PhotoCarousel`, crop/plant placeholders, Glide loading and 20-photo limit behavior. Depends on: T-002-04, T-002-05, T-002-07, T-006-02. Done when: AC-006-11 and AC-006-12 pass in light and dark.
- [ ] **T-006-04 [MOBILE] Implement queued uploads and retry**. Add `PhotoUploadWorker`, repeated multipart `photos` fields, owner-unique work, exponential backoff, five-attempt FAILED state and snackbar retry. Depends on: T-006-01, T-006-02. Done when: AC-006-04 through AC-006-09 and AC-006-15 pass.
- [ ] **T-006-05 [MOBILE] Implement photo deletion and logout cleanup**. Add confirmation deletion for uploaded photos, local pending removal and `LocalDataCleaner` cancellation/file cleanup. Depends on: T-006-03, T-006-04. Done when: AC-006-10 and AC-006-13 pass.
- [ ] **T-006-06 [BACKEND] Implement BD-06 crop photo contracts**. Add crop photo upload/delete endpoints, shared `Photo` schema, crop detail photos and crop summary thumbnails. Depends on: BD-06 Accepted entry and backend repository setup. Done when: AC-006-14 passes with backend tests and Swagger/API documentation updates.
- [ ] **T-006-07 [MOBILE] Close out photo integration**. Wire host-facing repository/component APIs and verify all acceptance criteria, rendering and restart behavior. Depends on: T-006-03, T-006-05, T-006-06, specs 007/008/010 as hosts. Done when: every AC-006 criterion has evidence and the spec status is set to Implemented.

## Acceptance evidence

`T-006-01` evidence: Room schema v4 exports `pending_uploads`; v3-to-v4 migration and pending DAO instrumented test pass on Infinix X678B - 14. `PhotoMapperTest` and `PhotoRepositoryImplTest` pass for DTO/entity mapping, queue rows and owner-specific delete endpoints. The 22-test connected suite passes.

| AC | Evidence |
|----|----------|
| AC-006-01 | Pending |
| AC-006-02 | Pending |
| AC-006-03 | Pending |
| AC-006-04 | Pending |
| AC-006-05 | Pending |
| AC-006-06 | Pending |
| AC-006-07 | Pending |
| AC-006-08 | Pending |
| AC-006-09 | Pending |
| AC-006-10 | Pending |
| AC-006-11 | Pending |
| AC-006-12 | Pending |
| AC-006-13 | Pending |
| AC-006-14 | Pending; backend BD-06 not implemented |
| AC-006-15 | Pending |
