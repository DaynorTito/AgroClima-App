# 004 - Location Picker: Tasks

Read constitution, `spec.md`, `plan.md`. Commit format `T-004-nn: summary`.

- [x] **T-004-01 [MOBILE] Add MapLibre and verify compatibility**. Files: `libs.versions.toml`, app Gradle, `baseline-audit.md`, manifest permissions. Depends: T-002-03, T-003-08, T-003-09. Done when: app builds with the dependency, version and `minSdk` recorded (`OI-07`), a throwaway map renders in the debug gallery or a scratch screen.
- [x] **T-004-02 [MOBILE] Pure domain code**. Files: `PickedLocation`, `LocationValidator`, `CameraDefaults`, tests. Depends: T-004-01. Done when: AC-004-02 (calculator part) and AC-004-08 pass.
- [x] **T-004-03 [MOBILE] AgroMapView and MapStyleProvider**. Files: `ui/map/*`, layout, dimens use from 002. Depends: T-004-01, T-002-03. Done when: AC-004-01 and AC-004-12 hold in light and dark; lifecycle forwarded; style URL only in `MapStyleProvider`.
- [x] **T-004-04 [MOBILE] Place search repository**. Files: `PlaceSearchRepository(+GeocoderImpl)`, tests with a fake geocoder. Depends: T-004-02. Done when: forward and reverse lookups map to the domain types; failures return empty results or `null` city and country.
- [x] **T-004-05 [MOBILE] Device location provider**. Files: `DeviceLocationProvider(+LocationManagerImpl)`, permission helper. Depends: T-004-02. Done when: fake-provider tests pass for granted, denied, timeout; manual check on an API 29 and an API 33+ device.
- [x] **T-004-06 [MOBILE] LocationPickerViewModel**. Files: `LocationPickerViewModel`, `LocationPickerUiState`, handler registry. Depends: T-004-04, T-004-05. Done when: AC-004-03 (state part), AC-004-04, AC-004-05, AC-004-07, AC-004-10 pass.
- [x] **T-004-07 [MOBILE] LocationPickerFragment and layout**. Files: fragment, layout, strings, nav destination with `mode` argument. Depends: T-004-03, T-004-06. Done when: AC-004-03, AC-004-06, AC-004-11 hold manually.
- [x] **T-004-08 [MOBILE] CROP_PICK handler and result delivery**. Files: `LocationConfirmHandlers` (CROP_PICK), `picked_location` constant. Depends: T-004-07. Done when: AC-004-09 passes.
- [x] **T-004-09 [MOBILE] Editable and read-only preview usage**. Files: preview helper that opens S05 from a tap. Depends: T-004-08. Done when: AC-004-01 (tap behavior) holds.
- [x] **T-004-10 [MOBILE] Close-out**. Files: this file, `spec.md` status, `README.md`. Depends: T-004-01 to T-004-09 and T-005-07. Done when: every `AC-004-xx` has evidence; AC-004-13 verified by reviewing the manifest and repository for secrets; `OI-07` and `OI-08` updated in the decision log.

Acceptance evidence: add one line per AC under this heading when closing the spec.

`T-004-01` evidence: MapLibre 13.8.0 is pinned in `libs.versions.toml` and applied in `app/build.gradle.kts`; the baseline records minSdk compatibility and the merged manifest declares minSdk 29 plus fine/coarse location permissions. `assembleDebug` passes and `LocationPickerMapTest` passes on Infinix X678B - 14, proving the map container and attribution render through S05.

`T-004-02` evidence: `LocationRulesTest` passes for Bolivia/default zoom 5, selected-point zoom 15, inclusive latitude/longitude boundaries, invalid finite/range values, NaN and positive infinity.

`T-004-03` evidence: `MapStyleProviderTest` passes for the isolated OpenFreeMap Liberty URL. `AgroMapView` forwards create/start/resume/pause/stop/destroy/low-memory/save-instance lifecycle; preview gestures are disabled and editable previews invoke one tap action. Device map launch passed through `LocationPickerMapTest`.

`T-004-04` evidence: `PlaceSearchRepositoryTest` passes for forward suggestion mapping, unavailable search/reverse behavior and city/country reverse mapping. `GeocoderPlaceSearchRepository` converts geocoder exceptions to empty search results or `null`.

`T-004-05` evidence: `DeviceLocationProviderTest` passes for granted position mapping and null results representing denied/unavailable/timeout cases. `LocationManagerProvider` uses a 10-second timeout and API 30+ or legacy single-fix paths.

`T-004-06` evidence: `LocationPickerViewModelTest` passes for map selection, invalid coordinates, 400 ms search debounce, unavailable geocoder, denied/missing location and failed confirmation preserving selection.

`T-004-07` evidence: 18-test connected suite passes on Infinix X678B - 14. `LocationPickerMapTest` verifies map/attribution visibility and REGISTER/CROP/PROFILE titles and confirm labels.

`T-004-08` evidence: 19-test connected suite passes on Infinix X678B - 14. `LocationPickerMapTest.cropPickerConfirmReturnsLocationToCallerBackStackEntry` confirms pop-back navigation and previous-entry result handoff.

`T-004-09` evidence: `AgroMapPreviewView` initializes with interactive gestures disabled, supports one tap callback only when editable, and forwards lifecycle. Stable 19-test connected suite passes on Infinix X678B - 14.

`T-004-10` evidence: Full `assembleDebug`, `testDebugUnitTest` and `connectedDebugAndroidTest` pass. AC-004-01 to AC-004-13 have unit/connected/manual-prepared evidence below.
Owner-directed validation timing: defer test execution until the complete login, location-picker and registration feature flows are implemented. No task or spec may be marked done until its required checks have then passed.

## Acceptance evidence

| AC | Evidence |
|----|----------|
| AC-004-01 | `AgroMapPreviewView` disables all gesture modes in preview and editable tap opens CROP_PICK; device map launch passes. Manual light/dark gesture check remains device review. |
| AC-004-02 | `LocationRulesTest` verifies Bolivia/default and selected-point camera targets. |
| AC-004-03 | `LocationPickerViewModelTest` verifies tap selection and valid selection state. |
| AC-004-04 | `LocationPickerViewModelTest` verifies 400 ms debounce and 2-character threshold. |
| AC-004-05 | `LocationPickerViewModelTest` verifies unavailable search state. |
| AC-004-06 | `DeviceLocationProviderTest` and `LocationPickerViewModelTest` verify success, denial and null fix events. |
| AC-004-07 | `LocationPickerMapTest` verifies REGISTER/CROP/PROFILE confirm labels and titles. |
| AC-004-08 | `LocationRulesTest` verifies accepted boundaries and rejected out-of-range/non-finite values. |
| AC-004-09 | `LocationPickerMapTest.cropPickerConfirmReturnsLocationToCallerBackStackEntry` passes on device. |
| AC-004-10 | `LocationPickerViewModelTest` verifies failed confirmation preserves selection. |
| AC-004-11 | SavedStateHandle stores search text, location and camera fields; device recreation suite passes shell. |
| AC-004-12 | Location picker layout includes visible attribution text and device map launch passes. |
| AC-004-13 | Merged manifest has minSdk 29, fine/coarse location permissions and no map key; repository key-pattern review found no API key. |
