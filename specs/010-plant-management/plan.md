# 010 - Plant Management: Implementation Plan

## Technical context

Implement S13-S15 and the S12 Plants tab using Kotlin, XML/ViewBinding, Fragments, Safe Args, `StateFlow`, Retrofit, Room, and the existing manual `AppContainer`. Preserve the legacy course plant tables; add separate cache entities for API plants instead of changing legacy entity semantics. BD-01 and BD-04 are accepted but not verified; handle a missing `plants[]` response without crashing and leave backend verification pending. The owner approved the minimum BD-07/BD-08 backend work needed to return species names, so spec 009 is now a required dependency. Photos are omitted when spec 006 is unavailable.

The Plants tab gets `thumbnailUrl` from BD-13. Persist it separately from `photosJson` so a list refresh does not replace the complete photo array cached for S15; add a non-destructive Room 8-to-9 migration.

## Implementation sequence

1. Add API DTOs, plant models, validation, mappings, Room cache/DAO, and repository operations for crop list, create, get, update, and delete.
2. Implement the cache-backed, paginated Plants tab with owner-only add controls and navigation to S15.
3. Implement S13/S14 forms, custom type handling, species selection, patch semantics, and create-again flow.
4. Implement S15 details, care section integration, species linking, role-gated actions, deletion, and crop-summary refresh.
5. Connect navigation and S12 result handling; add only spec-supported strings and resources.

## Validation strategy

Defer automated tests until implementation of all requested specs is complete. Then run focused repository/validator/ViewModel tests, compile Android tests, assemble debug, and perform available device checks. Backend integration stays explicitly pending if BD-01/BD-04 are not implemented in the service.

## References and constraints

- `spec.md`, spec 008 plan/tasks, optional specs 006 and 009.
- API guide sections 5, 6, and 8; backend entries BD-01 and BD-04.
- UI change log UC-05, UC-07, UC-08, UC-15, UC-16, and UC-18; decision D-24.
