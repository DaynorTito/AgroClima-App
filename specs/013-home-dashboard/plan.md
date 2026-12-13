# 013 - Home Dashboard: Implementation Plan

## Technical context

Compose existing repositories only: user profile, user-scope forecast, alerts, and recent crops. Use a single XML/ViewBinding Fragment and a `StateFlow` ViewModel. Each source refreshes independently; refresh requests run concurrently and one failure must not suppress other sections. Reuse the WeatherBlock and existing cache-backed repositories without adding endpoints.

## Implementation sequence

1. Add a dashboard state model and ViewModel that observes all four data sources and refreshes them concurrently.
2. Build S08 with location line, today card, next-days section, alert preview, crop preview, independent empty/error/loading states, and pull-to-refresh.
3. Wire actions to Alerts, Crops, S12, S10, and S18 using Navigation/Safe Args and existing destinations.
4. Trigger first-entry refresh and a refresh after returning when data is stale; persist Day/Week selection and preserve scroll state.

## Validation strategy

Run automated tests only after implementation of specs 007/008/010/011/012/013. Then test location derivation, independent failures, parallel refresh, preview limits, and selection state. Build, run unit tests, compile Android tests, and perform available device/offline/theme checks.

## References and constraints

- `spec.md`, specs 007, 008, 011, and 012.
- UI change log UC-02 and UC-04; decision D-34 for `tempMax`.
- Do not add a repository or endpoint; follow the existing Room-backed Repository and course guide patterns.
