# 011 - Weather Forecast: Implementation Plan

## Technical context

Use the authenticated Retrofit client for the existing user and crop forecast endpoints; always request `range=week`. Cache one forecast per scope in Room. Keep formatting and rendering in a state-driven `WeatherBlock` with no repository dependency so both S12 and S08 can reuse it. `weatherCode` is optional (BD-10 is Proposed), and no direct Open-Meteo request is allowed.

## Implementation sequence

1. Add forecast DTOs, domain models, Room entity/DAO, repository, and scope invalidation.
2. Add date/value formatting and a reusable state-driven WeatherBlock with Day/Week selection and attribution.
3. Implement S12 Forecast tab loading, cached/offline/error states, refresh and crop permission errors.
4. Expose user-scope forecast state for Home and connect crop-location invalidation from spec 007.

## Validation strategy

Run all automated validation only after the implementations of 010, 011, 012, and 013 are complete. Then verify `range=week`, one-entry-per-scope caching, fixed-clock formatting, optional/unknown weather codes, and error behavior; compile and assemble the Android app and perform available UI checks.

## References and constraints

- `spec.md`, spec 008 plan/tasks, spec 013.
- API guide sections 4 and 7; optional backend entry BD-10.
- Constitution `C-NET-12`; UI change log UC-24.
