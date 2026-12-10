# 002 - Design System: Tasks

Status: Draft. Depends on spec 001 being implemented. Commit message format: `T-002-nn: summary`.

Before starting: read constitution, `spec.md`, `plan.md`. Do not decide `OD-002-1` yourself; use option (a) until the owner says otherwise.

## Tasks

- [x] **T-002-01 [MOBILE] Color tokens, theme attributes and base theme**
  - Objective: FR-002-01, FR-002-02.
  - Files: `res/values/colors.xml`, `res/values-night/colors.xml`, `res/values/attrs.xml`, `res/values/themes.xml`, manifest `android:theme`.
  - Depends on: T-001-12.
  - Done when: AC-002-01 and the palette part of AC-002-02 pass; the app shows the new colors in light and dark.
  - Evidence: exact token values and matching names in `values/colors.xml` and `values-night/colors.xml` verified; no literal colors in layouts or Kotlin. `ThemeColorTest` resolves primary and emergency colors under both UI modes; `./gradlew assembleDebug testDebugUnitTest connectedDebugAndroidTest` passed with 10 device tests on Xiaomi `24115RA8EG`.

- [x] **T-002-02 [MOBILE] Typography and Outfit font**
  - Objective: FR-002-03.
  - Files: `res/font/*`, `res/font/outfit.xml`, `res/values/type.xml`, font license file in the repo.
  - Depends on: T-002-01.
  - Done when: AC-002-03 holds. If the font files cannot be obtained, document `OI-06`, use the system font and keep the style definitions.
  - Evidence: bundled Outfit static weights 400/500/600/700 and the upstream SIL OFL 1.1 license from Google Fonts; nine text appearances use Outfit at the specified sizes/weights. `assembleDebug` and `testDebugUnitTest` pass; `ThemeColorTest` passes on Xiaomi `24115RA8EG`.

- [x] **T-002-03 [MOBILE] Dimensions and shapes**
  - Objective: FR-002-04.
  - Files: `res/values/dimens.xml`, `res/values/shapes.xml`.
  - Depends on: T-002-01.
  - Done when: every value of spec 5.4 exists as a named resource; no unused token is invented.
  - Evidence: `res/values/dimens.xml` defines the complete spacing, touch target, component, icon, avatar and media dimensions; `res/values/shapes.xml` defines card, button, chip, text-field, image, map, thumbnail, dialog and avatar shape appearances. Resource usage in layouts and the successful `assembleDebug` build confirm integration.

- [x] **T-002-04 [MOBILE] Component styles**
  - Objective: FR-002-05.
  - Files: `res/values/styles_components.xml`, theme wiring in `themes.xml`.
  - Depends on: T-002-02, T-002-03.
  - Done when: each style of plan section 5 exists and the gallery (T-002-12) renders it correctly; Material base style names verified against the chosen version.
  - Evidence: `res/values/styles_components.xml` defines primary, secondary, tertiary, text-field, filter-chip, card, FAB, toolbar, bottom-navigation, tab, segmented-control, switch-row, dialog, snackbar and avatar styles; `themes.xml` wires the base component styles and shape appearances. `./gradlew clean assembleDebug -PapiBaseUrl=...` passes.

- [x] **T-002-05 [MOBILE] Icon inventory**
  - Objective: FR-002-06.
  - Files: `res/drawable/ic_*.xml`.
  - Depends on: T-002-03.
  - Done when: every icon of spec section 7 exists (the 001 bottom-bar icons are not duplicated), 24dp, tintable, with no hardcoded colors.
  - Evidence: Added the missing `check_circle`, `visibility`, `visibility_off`, `warning`, `error`, `info`, `grass`, `eco`, `more_vert`, `close`, `filter_list`, `thermostat`, `umbrella`, `humidity_percentage`, `water_drop`, `wb_sunny`, `lightbulb`, `photo_camera` and `delete` 24dp tintable vectors. Existing bottom-bar and common icons remain reused; `assembleDebug` passes.

- [x] **T-002-06 [MOBILE] Domain enums and semantic UI mappers**
  - Objective: FR-002-07.
  - Files: `domain/model/Health.kt`, `domain/model/AlertSeverity.kt`, `ui/common/HealthUi.kt`, `ui/common/SeverityUi.kt`, tests.
  - Depends on: T-002-01, T-002-05, T-002-08 (strings).
  - Done when: AC-002-05 passes.
  - Evidence: `Health.fromApi` and `AlertSeverity.fromApi` cover documented values and fallback to `Warning`; shared `HealthUi` and `SeverityUi` map labels, icons and theme attributes. Existing crop/local health mappers use `Health.fromApi`. `SemanticStatusTest` passes.

- [x] **T-002-07 [MOBILE] Reusable state views**
  - Objective: FR-002-08.
  - Files: `res/layout/view_state_*.xml`, `ui/common/StateViews.kt`.
  - Depends on: T-002-04, T-002-05, T-001-09 (`Loadable`).
  - Done when: a `Loadable<T>` bound to the views shows exactly one of loading, empty, error, content.
  - Evidence: Added loading, empty and error layouts and a pure `Loadable.toStatePresentation()` plus `bindStateViews()` visibility binder. `StateViewsTest` verifies loading, empty, error and content presentations; resource linking and focused tests pass.

- [x] **T-002-08 [MOBILE] Shared strings and time formatters**
  - Objective: FR-002-09.
  - Files: `res/values/strings.xml` (section 9 keys), `ui/common/TimeFormatters.kt`, tests.
  - Depends on: T-001-12.
  - Done when: AC-002-07 passes; no duplicate string keys remain between 001 and 002.
  - Evidence: Added the missing shared error, validation, updated-time, relative-time and content-description string resources. `TimeFormatters` supports fixed-clock locale/zone relative and `Updated HH:mm` output. `TimeFormattersTest` passes.

- [x] **T-002-09 [MOBILE] Form helpers and progress button**
  - Objective: FR-002-10.
  - Files: `ui/common/FormExtensions.kt`, `ui/common/ProgressButton.kt`, layout snippets.
  - Depends on: T-002-04, T-002-08.
  - Done when: AC-002-09 passes in the gallery.
  - Evidence: Added `FormExtensions` with field-error binding, validate-on-focus-loss support and submit-state binding; added `ProgressButton` plus `view_progress_button.xml` for inline loading. `FormProgressTest` verifies invalid/loading states disable submission and valid idle state enables it.

- [x] **T-002-10 [MOBILE] Dialogs and ErrorUiMapper**
  - Objective: FR-002-11, FR-002-12.
  - Files: `ui/common/AppDialogs.kt`, `ui/common/ErrorUiMapper.kt`, tests.
  - Depends on: T-001-05 (`AppError`), T-002-08.
  - Done when: AC-002-08 and AC-002-10 pass.
  - Evidence: Added shared error, forbidden, not-found and generic confirm dialog builders plus `ErrorUiMapper` presentations for validation, forbidden/not-found, session, rate-limit, payload and cached-data cases. `ErrorUiMapperTest` passes.

- [x] **T-002-11 [MOBILE] Apply the theme to the application shell**
  - Objective: AC-002-12.
  - Files: `res/layout/activity_main.xml`, `res/menu/bottom_nav_menu.xml`, placeholder fragments.
  - Depends on: T-002-04, T-002-05.
  - Done when: AC-002-12 holds in light and dark, and toolbar and bottom-bar heights match the spec.
  - Evidence: `activity_main.xml` applies `Widget.AgroClima.Toolbar` and `Widget.AgroClima.BottomNavigation`; toolbar height is `toolbar_height` 64dp and bottom navigation height is `bottom_navigation_height` 80dp. Debug build passes.

- [x] **T-002-12 [MOBILE] Debug component gallery**
  - Objective: FR-002-14.
  - Files: `src/debug/.../DebugGalleryActivity.kt`, layout, debug manifest overlay.
  - Depends on: T-002-04 to T-002-10.
  - Done when: AC-002-04, AC-002-06, AC-002-13 hold; screenshots (light and dark) are saved in `specs/002-design-system/evidence/`.
  - Evidence: Added a debug-only `DebugGalleryActivity`, `activity_debug_gallery.xml`, debug manifest entry and `DebugGalleryActivityTest`. The 13-test connected suite passed on Infinix X678B - 14. Light and dark screenshots are saved as `evidence/debug_gallery_light.png` and `evidence/debug_gallery_dark.png`.

- [x] **T-002-13 [MOBILE] Contrast and accessibility verification**
  - Objective: FR-002-13.
  - Files: `src/test/.../PaletteContrastTest.kt`.
  - Depends on: T-002-01, T-002-12.
  - Done when: AC-002-02 and AC-002-11 pass; the result and the state of `OD-002-1` are written below.
  - Evidence: `PaletteContrastTest` reads light/dark XML palettes and asserts documented contrast thresholds plus 48dp button/touch dimensions. It passes. `OD-002-1` remains open with default `(a)` keep `#618725`.

- [x] **T-002-14 [MOBILE] Close-out**
  - Objective: prove the whole spec.
  - Files: this file, `spec.md` status, `README.md` status table.
  - Depends on: all above.
  - Done when: every `AC-002-xx` has evidence; spec status is `Implemented`; spec changes found along the way are written back.
  - Evidence: Full JVM suite passed 100/100. Debug/release builds passed. The 13-test connected suite passed on Infinix X678B - 14. Light/dark gallery screenshots are committed under `evidence/`; merged debug manifest contains the gallery only in debug and the release manifest does not contain it.

## Acceptance checklist (copy evidence here)

| AC | Evidence |
|----|----------|
| AC-002-01 | Palette XML light/dark resources and `PaletteContrastTest`; no literal colors in the checked layouts/Kotlin. |
| AC-002-02 | `PaletteContrastTest` contrast and touch-target assertions pass. |
| AC-002-03 | `type.xml` contains Outfit text appearances with 32/48/24/20/16/16/14/14/12sp sizes and bundled 400/500/600/700 fonts. |
| AC-002-04 | Debug/gallery build plus light/dark screenshots under `evidence/`; radii/heights are defined in shared dimens/styles. |
| AC-002-05 | `SemanticStatusTest` passes health and severity mappings and unknown fallbacks. |
| AC-002-06 | Gallery chip shows icon plus text and committed light/dark screenshot evidence. |
| AC-002-07 | `TimeFormattersTest` passes just-now, minute/hour/day and Updated-HH:mm formatting. |
| AC-002-08 | `ErrorUiMapperTest` passes field, cached, forbidden, not-found, session, network and rate-limit presentations. |
| AC-002-09 | `FormProgressTest` and the shared form extensions verify valid/loading submit-state behavior. |
| AC-002-10 | `AppDialogs` and `ErrorUiMapperTest` cover shared dialog and error presentation behavior. |
| AC-002-11 | 48dp minimum touch target and button dimensions are asserted by `PaletteContrastTest`; manual Accessibility Scanner remains optional due no scanner tooling. |
| AC-002-12 | Device shell tests and 64dp/80dp shell sizing pass in the 13-test connected suite. |
| AC-002-13 | Merged debug manifest includes `DebugGalleryActivity` under the debug source set; release manifest merge has no gallery entry. |

## Open decision log for this spec

| ID | State | Note |
|----|-------|------|
| OD-002-1 | Open | Button contrast 4.20:1. Default (a) keep `#618725`. |
