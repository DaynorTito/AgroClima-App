# 009 - Species Catalog: Implementation Plan

## Technical context

Implement the Android portion of the accepted BD-07 and BD-08 contracts with the existing Retrofit, kotlinx.serialization, Room, MVVM, XML and ViewBinding patterns. The API guide does not yet document the species endpoints; the accepted backend change register and this spec are the contract sources.

The mobile app must not contain a local species seed or inferred care values. OI-10 remains open, so every care value comes from the API and an absent value remains `null`. Backend catalog seeding and backend integration verification remain outside this Android repository.

## Implementation sequence

1. Add species search and plant care domain/DTO mappings, API methods, repository interfaces and Room-backed care cache. Keep cache invalidation exposed for the plant-linking owner in spec 010.
2. Build S16 as an XML Fragment with toolbar search, 400 ms debounce, a 2-character minimum, 20-item pagination, empty/error states and a `PickedSpecies` back-stack result.
3. Add a reusable care section view and ViewModel with loading, cached/offline, no-species, no-data and retry/error states. Do not wire it into S15 until spec 010 owns that screen.
4. Verify focused behavior and Android compilation. Keep backend, device-only rendering checks, S15 integration and spec close-out pending until their owners provide the required evidence.

## Validation strategy

- Focused unit coverage for search debounce/minimum length/pagination/result behavior and DTO/domain mapping.
- `:app:assembleDebug` and `:app:testDebugUnitTest` after the mobile feature is implemented.
- `:app:compileDebugAndroidTestKotlin` for Room schema and ViewBinding integration.
- Manual light/dark, keyboard focus, back-stack result, rotation and offline-cache checks on a device.
- Backend checks for AC-009-01 to AC-009-05 require the separate backend repository and remain pending here.

## Dependencies and unresolved decisions

- The spec itself lists 001, 002 and 003 as dependencies. The roadmap additionally lists 008; this conflict is recorded in `open-questions.md`. The implementation below remains independent of the S12 host and S15 integration.
- OI-10 is unresolved. Do not add a mobile seed or populate agronomic numeric values.
- BD-07 and BD-08 are Accepted, not Implemented. Mobile code may consume their documented contracts; end-to-end integration remains pending.

## References

- `spec.md`, constitution C-ARCH-01 through C-ARCH-11, C-UI-01 through C-UI-10, C-DATA-01 through C-DATA-06 and C-NET-03/C-NET-04.
- `docs/api/backend-change-register.md` BD-07 and BD-08.
- `docs/architecture/decision-log.md` D-15, D-16, D-29 and OI-10.
- `docs/ui/ui-spec-change-log.md` UC-07 and UC-08.
- `AgroClimaService/docs/GUIA_API_CLIENTE.md` sections 6 and 8 for existing plant/environment contract context; species routes are not documented there.
