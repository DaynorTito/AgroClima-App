# 010 - Plant Management: Implementation Plan

## Technical context

Implement the crops Plants tab and S13-S15 with Room cache and Retrofit repositories. Species and care come from spec 009; photos come from spec 006 components.

## Implementation sequence

1. Add plant remote DTO/API/repository/Room cache and pagination.
2. Implement the Plants tab list, FAB, owner/member behavior and crop details integration.
3. Implement S13/S14 forms, bulk create, PATCH changes and species selection.
4. Implement S15 detail, edit/delete/actions, care/preview and photo host integration.
5. Implement backend BD-04 top-level `plants[]` and BD-01 null-clearing behavior.
6. Wire result refreshes and cache updates; defer validation until owner-directed final test.

## Validation strategy

User explicitly defers tests and validation until end of implementation.

## References

- `spec.md`, constitution `C-ARCH-*`, `C-DATA-*`, `C-NET-*`, `C-UI-*`, `C-TEST-*`.
- Backend register BD-01 and BD-04.
- UI change log UC-15, UC-16 and UC-18.
