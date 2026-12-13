# 009 - Species Catalog: Implementation Plan

## Technical context

Implement the Android and backend portions of the accepted BD-07 and BD-08 contracts with the existing Retrofit, kotlinx.serialization, Room, MVVM, XML, ViewBinding, Express, and Sequelize patterns. The API guide does not yet document the species endpoints; the accepted backend change register and this spec are the contract sources.

The mobile app must not contain a local species seed or inferred care values. Seed the server-owned catalog from the owner-approved initial list and attribute it to FAO ECOCROP under CC BY 4.0. No runtime external API is used, so no token or monthly quota is required. OI-10 remains open for agronomic thresholds: every unverified numeric care value stays `null`.

## Implementation sequence

1. Add the species table and reviewed initial catalog in the backend, plus authenticated search and lookup methods.
2. Link species to plants on create/update, copy only non-null environmental limits, track that source, and include species display names in plant responses. Add bulk-created plant identifiers per BD-04.
3. Add Android species search and plant care DTOs, repository methods, and Room-backed care cache. Keep cache invalidation exposed for plant linking in spec 010.
4. Build S16 as an XML Fragment with toolbar search, 400 ms debounce, a 2-character minimum, 20-item pagination, empty/error states and a `PickedSpecies` back-stack result.
5. Add a reusable care section view and ViewModel with loading, cached/offline, no-species, no-data and retry/error states.
6. After implementation of all requested features, run focused backend and Android validation. Keep unsupported numeric thresholds null and record manual checks separately.

## Validation strategy

- Focused unit coverage for search debounce/minimum length/pagination/result behavior and DTO/domain mapping.
- `:app:assembleDebug` and `:app:testDebugUnitTest` after the mobile feature is implemented.
- `:app:compileDebugAndroidTestKotlin` for Room schema and ViewBinding integration.
- Manual light/dark, keyboard focus, back-stack result, rotation and offline-cache checks on a device.
- Backend tests for seed metadata, search, validation, linking, unlinking, and copied requirements.

## Dependencies and unresolved decisions

- The spec itself lists 001, 002 and 003 as dependencies. The roadmap additionally lists 008; this conflict is recorded in `open-questions.md`. The implementation below remains independent of the S12 host and S15 integration.
- OI-10 remains unresolved for numeric agronomic limits and scientific-name verification. Do not populate those values unless a source is verified.
- The owner approved implementing BD-07/BD-08 in `AgroClimaService`; no runtime taxonomy API or API token is needed.

## References

- `spec.md`, constitution C-ARCH-01 through C-ARCH-11, C-UI-01 through C-UI-10, C-DATA-01 through C-DATA-06 and C-NET-03/C-NET-04.
- `docs/api/backend-change-register.md` BD-07 and BD-08.
- `docs/architecture/decision-log.md` D-15, D-16, D-29 and OI-10.
- `docs/ui/ui-spec-change-log.md` UC-07 and UC-08.
- `AgroClimaService/docs/GUIA_API_CLIENTE.md` sections 6 and 8 for existing plant/environment contract context; species routes are not documented there.
