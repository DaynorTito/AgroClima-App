# 015 - User Profile: Implementation Plan

## Technical context

Implement the profile screens as XML Fragments with ViewBinding and `StateFlow` ViewModels. Use the existing `UserRepository` for cached profile reads, refresh, profile updates, password changes and location changes. Reuse spec 014's `AlertPreferencesRepository` for the shared switch and spec 004's location picker in `PROFILE_CHANGE` mode.

BD-01 (`null` clears city/country) is Accepted but not verified by the backend. Spec 011's forecast cache is not present, so the location flow can update the user profile cache but cannot yet invalidate a forecast cache.

## Implementation sequence

1. Build the Profile root screen from the Room-backed profile flow, including refresh, map preview and shared alert switch.
2. Add Edit Profile form validation and send only changed fields, preserving omitted-vs-null semantics.
3. Add Change Password validation and map errors by HTTP status and `error.code`; never persist or log password values.
4. Handle `PROFILE_CHANGE` results by updating the user through the repository, refreshing the cached profile and returning to Profile.
5. Add confirmed logout and route to Welcome with the back stack cleared.
6. Map every acceptance criterion to automated or manual evidence; leave forecast invalidation and backend-dependent behavior explicitly pending.

## Validation strategy

- Repository/API: MockWebServer tests for PATCH payloads and location PUT/cache updates.
- Validation: unit tests for form bounds, empty required fields and password rules.
- Build checks: `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:compileDebugAndroidTestKotlin`.
- Manual checks still required: offline profile, refresh failure, map, navigation, password field handling, logout, rotation, light/dark rendering and device behavior.

## References and constraints

- `spec.md`, constitution rules `C-ARCH-*`, `C-NET-*`, `C-UI-*`, `C-SEC-*`, `C-DATA-05`, `C-TEST-*`.
- UI Spec S19-S21 and S05 `PROFILE_CHANGE`; API guide section 4.
- Backend register BD-01; decision log D-06, D-08 and D-10; UI change log UC-01, UC-16 and UC-17.
- Upstream specs 003, 004 and 014; spec 011 is required to complete forecast-cache invalidation.
