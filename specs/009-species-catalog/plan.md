# 009 - Species Catalog: Implementation Plan

## Technical context

Add a backend-owned species catalog, seeded once from reviewed data, plus mobile search and care-cache components. No runtime external species API is used.

## Implementation sequence

1. Add the `species` Room/table model and idempotent seed migration/script with the ten approved species. Keep every unverified numeric/care field `null`.
2. Add species search validation, repository/service/controller routes and pagination.
3. Add plant care lookup and species-link validation/requirement auto-fill.
4. Add mobile species DTO/domain/repository/Room care cache and S16 search fragment.
5. Add the reusable `CareSection` component and wire the 422/404/error states.
6. Update Swagger, API guide/change registers and task evidence; do not mark complete until owner sign-off for seed values.

## Validation strategy

User explicitly defers tests and validation until end of implementation. Record test and manual checks in tasks for final execution.

## References

- `spec.md`, constitution `C-ARCH-*`, `C-DATA-*`, `C-NET-*`, `C-UI-*`, `C-TEST-*`.
- Backend register BD-07 and BD-08.
- Decision log D-15, D-16, D-29.
- UI change log UC-07 and UC-08.
