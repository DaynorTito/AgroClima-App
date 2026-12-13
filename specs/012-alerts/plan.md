# 012 - Alerts: Implementation Plan

## Technical context

Implement the mobile alerts feature using Retrofit, Room, Fragments, ViewBinding, and `StateFlow`. The local backend currently exposes only `GET /crops/{cropId}/alerts`; it does not expose the accepted BD-09 aggregate `GET /alerts`. Per the spec's fallback, aggregate the existing endpoint across accessible crops, deriving crop identity from the parent crop. Keep seen state local and clear alert tables through the existing logout cleaner. Do not modify the backend repository in this task.

## Implementation sequence

1. Add alert API/domain DTOs, Room cache and seen entities/DAOs, repository, pagination/aggregation, title derivation, and cache replacement/housekeeping.
2. Implement S17 list/filter/loading/offline states and S18 detail with crop navigation.
3. Integrate the Advice tab and live unseen badge into bottom navigation; register no server-side seen state.
4. Connect logout cleanup and record BD-09 integration status; retain the adapter boundary for a later aggregate endpoint.

## Validation strategy

Defer automated tests until all requested feature implementations are complete. Then validate aggregation and replacement behavior, title/description derivation, seen housekeeping, paging, UI state, and badge behavior. Run build, unit tests, Android test compilation, and available device checks. The mobile fallback does not mark BD-09 backend work verified.

## References and constraints

- `spec.md`, specs 008-011, 013; constitution's API error, Room, MVVM, and cleanup rules.
- API guide section 5; backend register BD-09; UI change log UC-02, UC-03, UC-04, UC-21, and UC-28.
- Decision log D-12, D-25, and D-38.
