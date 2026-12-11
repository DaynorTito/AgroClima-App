# 010 - Plant Management: Tasks

Commit format: `T-010-nn: summary`.

- [ ] **T-010-01 [BACKEND] Implement BD-04 bulk create response**. Add top-level `plants[]` in request order and presenter/Swagger updates. Depends on: 008. Done when: `POST /crops/{id}/plants` returns both crop and created plants.
- [ ] **T-010-02 [BACKEND] Verify/null-clearing BD-01 for plants**. Ensure PATCH description/speciesId semantics match BD-01/BD-08. Depends on: T-009-04. Done when: explicit null clears only allowed fields.
- [ ] **T-010-03 [MOBILE] Add plant contracts and Room cache**. Add API DTOs, `PlantRepository`, mappers and cache entities/DAO. Depends on: spec 008 and T-009-05. Done when: list/detail/cache sources are implemented behind one repository.
- [ ] Evidence for T-010-03 remains deferred until final validation.
- [ ] **T-010-04 [MOBILE] Build Plants tab**. Replace the placeholder with real list/FAB/empty/paging/role behavior. Depends on: T-010-03. Done when: S12 Plants tab is wired to crop id and opens S15.
- [ ] **T-010-05 [MOBILE] Build S13 Add Plant**. Add form/validation, bulk create, species result and save modes. Depends on: T-010-03, T-009-06. Done when: create and save-another flows are implemented.
- [ ] **T-010-06 [MOBILE] Build S14 Edit Plant**. Add prefill, changed-only PATCH, explicit-null semantics and custom-type mapping. Depends on: T-010-03, T-009-06. Done when: edit form sends only changed fields.
- [ ] **T-010-07 [MOBILE] Build S15 Plant Details**. Add hero, health/species/description/care/owner actions/delete. Depends on: T-010-04, T-009-07. Done when: detail and owner actions are implemented.
- [ ] **T-010-08 [MOBILE] Wire species and photos into plants**. Connect S13-S15 species selection and spec 006 photo components. Depends on: T-010-05, T-010-07, 006. Done when: species and photo actions call their owning repositories.
- [ ] **T-010-09 [MOBILE/BACKEND] Close out plant management**. Update swagger/docs/spec/status and refresh crop summary after mutations. Depends on: T-010-01, T-010-02, T-010-08. Deferred validation: end of implementation.

## Acceptance evidence

Tests and manual evidence deferred by owner instruction. Record evidence in this file at final validation.
