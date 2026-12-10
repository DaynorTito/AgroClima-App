---
id: 004
name: location-picker
status: Implemented
priority: P0
type: Mobile only (no backend call in this spec)
depends_on: [001]
prerequisite_tasks: [T-002-01, T-002-02, T-002-03, T-003-08, T-003-09]
screens: [S05 Your Location, map components reused by S10, S11, S12, S19]
open_items: [OI-07, OI-08]
---

# 004 - Location Picker and Map Components

## 1. Objective

Provide the shared map components and the "Your location" screen that lets the user choose a geographic point, search a place, or use the device position, in three modes. One point per location (decision D-05); polygons are out of scope.

## 2. Scope

In: `AgroMapView` wrapper (modes PREVIEW and PICKER), map style configuration, S05 screen, place search, device location, reverse geocoding, `PickedLocation` result, mode handlers (CROP_PICK implemented here; REGISTER by 005; PROFILE_CHANGE by 015).

Out: calling `POST /users` or `PUT /users/me/location` (owned by 005 and 015); backend location search (OUT).

## 3. Technology

| Item | Rule |
|------|------|
| Map library | MapLibre Native Android. Add the dependency here. Verify at implementation that its `minSdk` is compatible with 29 (`OI-07`). |
| Tiles and style | An OpenFreeMap vector style (no API key). The exact style URL is taken from the provider's documentation at implementation time. No keys anywhere (C-SEC-02). |
| Dark map | Use a dark style only if the provider offers one; otherwise use the light style in dark mode (`OI-08`, change log UC-09). |
| Attribution | The provider's attribution (OpenStreetMap contributors and tile provider) stays visible on every map. |
| Geocoding | Android `Geocoder` (forward and reverse). Work runs off the main thread. When `Geocoder.isPresent()` is false, search is disabled with a helper text and selection works by map only; city and country stay `null`. |
| Device position | Android `LocationManager` (no Google Play services dependency). Permission `ACCESS_FINE_LOCATION` requested only when the user taps the button; `ACCESS_COARSE_LOCATION` is declared with it as the system requires. |

## 4. Contract

```kotlin
data class PickedLocation(
    val latitude: Double,       // -90..90
    val longitude: Double,      // -180..180
    val city: String?,          // resolved by Geocoder, optional
    val country: String?,
)

enum class LocationPickerMode { REGISTER, PROFILE_CHANGE, CROP_PICK }

interface LocationConfirmHandler {          // one per mode
    suspend fun confirm(location: PickedLocation): LocationConfirmResult
}
sealed interface LocationConfirmResult { data object Done; data class Failed(val error: AppError) }
```

Navigation arguments: `mode`, optional `initialLatitude`, `initialLongitude`. Result for `CROP_PICK`: `PickedLocation` stored in the previous back stack entry's `SavedStateHandle` under key `picked_location`.

## 5. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-004-01 | `AgroMapView` has two modes. PICKER: interactive map with one marker. PREVIEW: not interactive (gestures disabled), marker at the saved point; when marked editable, a tap opens S05 in `CROP_PICK` mode. |
| FR-004-02 | Initial camera: zoom 15 on the known point; without a point, zoom 5 centered on Bolivia (-16.5, -64.5). |
| FR-004-03 | S05 layout (top to bottom): toolbar with back arrow and title per mode; search field with `search` icon; map (fills the space, minimum 280dp); zoom in and zoom out buttons; outlined button "Use my current location" with `my_location` icon; read-only line `Selected: {city}, {country}` (or `Selected: {lat}, {lng}` with 4 decimals when unresolved); filled primary button fixed at the bottom. |
| FR-004-04 | Titles and button labels: REGISTER "Your location" / "Create account"; PROFILE_CHANGE "Change location" / "Save location"; CROP_PICK "Crop location" / "Confirm location". The button is disabled until a point is selected and shows progress while confirming. |
| FR-004-05 | A tap on the map moves the marker and updates the selected-place line. Dragging the marker is optional and may be omitted (change log UC-27). |
| FR-004-06 | Search: minimum 2 characters, debounce 400 ms, results in a dropdown (name, region, country). Selecting a result moves the marker and the camera. Helper "Type at least 2 characters" for shorter input. |
| FR-004-07 | "Use my current location": request the permission; granted -> take one fix (timeout 10 s), move marker and camera; denied or unavailable -> snackbar "Location permission denied. Choose a point on the map." |
| FR-004-08 | Reverse geocoding fills city and country after each selection. Failure leaves them `null` and does not block confirmation. |
| FR-004-09 | Coordinates are validated (-90..90, -180..180); an invalid point shows "Select a valid location" and keeps the button disabled. |
| FR-004-10 | Confirm calls the `LocationConfirmHandler` of the mode. `Done` closes the screen (navigation decided by the owner of the handler). `Failed` is presented with `ErrorUiMapper`; the screen stays open with the selection kept. |
| FR-004-11 | `CROP_PICK` handler returns the `PickedLocation` as a navigation result and goes back. |
| FR-004-12 | The selection and camera survive rotation and process recreation (ViewModel plus `SavedStateHandle`). |
| FR-004-13 | Manifest declares `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` and nothing else new. |

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-004-01 | PICKER and PREVIEW render in light and dark; PREVIEW ignores pan, zoom and rotate gestures; an editable PREVIEW opens S05 on tap. | Manual |
| AC-004-02 | Initial camera matches FR-004-02 with and without a point. | Unit (camera calculator) plus manual |
| AC-004-03 | Tapping the map moves the single marker and updates `Selected:`; the format uses 4 decimals when unresolved. | Unit plus manual |
| AC-004-04 | Search triggers after 2 characters and 400 ms of inactivity, ignores shorter text, and selecting a result moves marker and camera. | Unit with test dispatcher |
| AC-004-05 | With `Geocoder` unavailable the search field is disabled and the screen still works by map. | Unit |
| AC-004-06 | Permission granted -> marker at the device position; denied -> the exact snackbar text; neither crashes when the device has no fix (timeout handled). | Manual plus unit with fake provider |
| AC-004-07 | Button labels and titles match FR-004-04 for every mode; the button is disabled until a point exists. | Unit |
| AC-004-08 | Invalid coordinates are rejected by the validator (boundaries -90, 90, -180, 180 accepted; beyond rejected). | Unit |
| AC-004-09 | `CROP_PICK` returns the picked location to the caller through the `SavedStateHandle` key `picked_location` and navigates back. | Instrumented |
| AC-004-10 | A `Failed` handler result keeps the selection and shows the mapped error. | Unit |
| AC-004-11 | Rotation keeps marker, camera and search text. | Manual |
| AC-004-12 | Attribution is visible on the picker and preview maps. | Manual |
| AC-004-13 | No API key or secret exists in the repository for the map; the merged manifest adds only the two location permissions. | Review |

## 7. Dependencies and references

Upstream: 001, design-system foundation tasks T-002-01 through T-002-03, and implemented login and chrome tasks T-003-08 and T-003-09. Per D-42, remaining design-system tasks and spec close-out do not block this feature. Downstream: 005 (REGISTER handler), 007 (CROP_PICK, previews), 008 (preview), 015 (PROFILE_CHANGE handler and preview).
References: UI Spec S05, sections 2.4 and 3.4; constitution `C-NET-01`, `C-SEC-03`; decision log D-05, D-27; change log UC-09, UC-10, UC-27.
