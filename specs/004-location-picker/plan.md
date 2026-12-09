# 004 - Location Picker: Technical Plan

## 1. Components

```text
ui/map/AgroMapView.kt            wrapper around MapLibre MapView (modes, marker, camera, attribution)
ui/map/MapStyleProvider.kt       chooses light or dark style URL; single place for the provider
ui/location/LocationPickerFragment.kt, LocationPickerViewModel.kt, LocationPickerUiState.kt
domain/location/LocationConfirmHandler.kt     confirmation contract
domain/location/PickedLocation.kt, LocationValidator.kt, CameraDefaults.kt
data/location/PlaceSearchRepository.kt (+GeocoderImpl)   forward search, reverse lookup
data/location/DeviceLocationProvider.kt (+LocationManagerImpl)
```

## 2. Decisions

| ID | Decision | Reason |
|----|----------|--------|
| D-004-1 | All MapLibre types are confined to `AgroMapView` and `MapStyleProvider`. Nothing else imports MapLibre. | The provider can change without touching screens (UI Spec 2.4). |
| D-004-2 | `AgroMapView` forwards the MapView lifecycle (`onStart`, `onResume`, `onPause`, `onStop`, `onDestroy`, `onLowMemory`, `onSaveInstanceState`) from the Fragment's view lifecycle. | MapLibre requires it; avoids leaks. |
| D-004-3 | Camera defaults and coordinate validation are pure Kotlin (`CameraDefaults`, `LocationValidator`). | Unit-testable without a map. |
| D-004-4 | Device position uses `LocationManager`: on API 30+ `getCurrentLocation`; on API 29 one `requestLocationUpdates` fix with a 10 s timeout. Both paths request a fresh fix rather than using a potentially stale last-known location. | No Google Play services; minSdk is 29. |
| D-004-5 | `Geocoder` calls: API 33+ listener variants, below that blocking calls on `Dispatchers.IO`. Results are mapped to `PlaceSuggestion(name, region, country, lat, lng)`. | API differences. |
| D-004-6 | Search is a `Flow` pipeline: `debounce(400)`, `distinctUntilChanged`, `filter { length >= 2 }`, `mapLatest`. | AC-004-04, cancels stale requests. |
| D-004-7 | Zoom buttons call the map camera `zoomIn` and `zoomOut` helpers on the wrapper. | MapLibre has no built-in zoom buttons. |
| D-004-8 | Marker is a single annotation; a tap replaces its position. Drag is omitted unless time remains. | Time-box (UC-27). |
| D-004-9 | `REGISTER` uses the graph-scoped registration ViewModel as its handler; `CROP_PICK` returns the result through the previous entry's `SavedStateHandle`; `PROFILE_CHANGE` is added by 015. | Registration credentials stay in their graph-scoped in-memory state and are never copied into navigation arguments. |

## 3. Setup notes

- Add the MapLibre dependency and any style/Glide-free requirements; record the version and its `minSdk` in `baseline-audit.md` (`OI-07`).
- Manifest: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`.
- Map attribution view must not be hidden by custom layouts.
- Check the provider's usage terms at implementation time; the OpenFreeMap service is community funded.

## 4. Test strategy

Unit: `LocationValidator`, `CameraDefaults`, search pipeline, `LocationPickerViewModel` (confirm paths, failures, labels per mode, disabled button). Instrumented: result delivery for CROP_PICK. Manual: gestures, light/dark styles, permission flows on API 29, 33 and 36 devices or emulators, rotation.

## 5. Risks

| Risk | Mitigation |
|------|------------|
| MapLibre minSdk or API surface differs from expectation | Verify first (T-004-01) and adapt the wrapper only |
| Tile service downtime or policy change | Style URL isolated in `MapStyleProvider`; document alternative providers |
| Geocoder missing on some devices | Search disabled gracefully (AC-004-05) |
| Location fix slow indoors | 10 s timeout, clear snackbar, manual selection always possible |
