---
id: 002
name: design-system
status: Implemented
priority: P0
type: Mobile only (no backend change required)
depends_on: [001]
backend_entries: []
open_decisions: [OD-002-1]
---

# 002 - Design System

## 1. Objective

Provide the visual foundation and the shared UI building blocks used by every screen: color tokens for light and dark themes, typography, dimensions and shapes, component styles, the icon inventory, semantic UI mappings (health and alert severity), reusable state views, form helpers, dialogs and error presentation, shared strings and formatters.

## 2. Scope

In scope: everything listed in the objective, plus a debug-only component gallery used to verify both themes.

Out of scope: screen layouts (owner specs), map UI (004), weather icons and weather code mapping (011), feature-specific dialogs and strings (owner specs; they reuse the shared builders), the theme-mode setting and its persistence (014), launcher icon artwork.

## 3. Actors

Developer or implementation agent. End users benefit indirectly through consistent, accessible screens.

## 4. Preconditions

- Spec 001 is implemented (application shell, `AppError`, string resource conventions).
- The Outfit font files (weights 400, 500, 600, 700) are available locally. Verify the font license when downloading and keep the license file in the repository (`OI-06`).

## 5. Design tokens (source: UI Spec section 2, copied here so agents need not re-read it)

### 5.1 Colors

Resource names are identical in `res/values/colors.xml` (light) and `res/values-night/colors.xml` (dark).

| Resource | Light | Dark |
|----------|-------|------|
| `primary` | `#618725` | `#A8CF63` |
| `on_primary` | `#FFFFFF` | `#1F3300` |
| `primary_container` | `#DDEBB8` | `#3F5A10` |
| `on_primary_container` | `#1B2D00` | `#DDEBB8` |
| `primary_text` | `#4B6A1B` | `#A8CF63` |
| `background` | `#FAFBF5` | `#12140E` |
| `surface` | `#FFFFFF` | `#1B1E15` |
| `surface_variant` | `#E4E8D8` | `#2B2F22` |
| `on_surface` | `#1B1D17` | `#E3E4D9` |
| `on_surface_variant` | `#5B6050` | `#C3C8B5` |
| `outline` | `#8A9078` | `#8A9078` |
| `status_healthy` | `#3F8F2F` | `#7CC46B` |
| `status_monitoring` | `#B98600` | `#F2C94C` |
| `status_warning` | `#D4640A` | `#FFA45B` |
| `status_emergency` (also error) | `#BA1A1A` | `#FF8A80` |

Theme attributes (declared in `attrs.xml`, set in the theme, used from layouts as `?attr/...`): `colorPrimaryText`, `colorStatusHealthy`, `colorStatusMonitoring`, `colorStatusWarning`, `colorStatusEmergency`. Material 3 attributes (`colorPrimary`, `colorOnPrimary`, `colorPrimaryContainer`, `colorOnPrimaryContainer`, `colorSurface`, `colorSurfaceVariant`, `colorOnSurface`, `colorOnSurfaceVariant`, `colorOutline`, `colorError`, `android:colorBackground`) map to the resources above. Cards use tonal surfaces in dark mode instead of shadows.

### 5.2 Contrast audit (computed during analysis, WCAG 2.x relative luminance)

| Pair | Light | Dark | Requirement |
|------|-------|------|-------------|
| `on_primary` on `primary` | **4.20** | 7.68 | 4.5 for text |
| `on_primary_container` on `primary_container` | 11.71 | 6.21 | 4.5 |
| `primary_text` on `background` / `surface` | 5.98 / 6.22 | 10.40 / 9.47 | 4.5 |
| `on_surface` on `background` / `surface` | 16.35 / 17.01 | 14.46 / 13.16 | 4.5 |
| `on_surface_variant` on `surface` / `surface_variant` | 6.49 / 5.21 | 9.85 / 7.99 | 4.5 |
| `outline` on `background` / `surface` | 3.18 / 3.31 | 5.60 / 5.10 | 3.0 (borders) |
| `status_healthy` on `surface` | **4.05** | 8.02 | 3.0 (icons), 4.5 if used as text |
| `status_monitoring` on `surface` | **3.24** | 10.65 | same |
| `status_warning` on `surface` | **3.73** | 8.62 | same |
| `status_emergency` on `surface` | 6.46 | 7.40 | same |

Findings that shape this spec:

1. White on the brand green is 4.20:1. The UI Spec accepts it for 14sp medium button labels, but WCAG AA asks for 4.5:1 for text that is not "large". This is recorded as open decision `OD-002-1` (section 11). Default until the owner decides: keep `#618725` exactly as the UI Spec states.
2. In the light theme the status colors (healthy, monitoring, warning) fall below 4.5:1 on surfaces. Therefore status colors are used for icons, indicator shapes and chip strokes, never for body text; the status label text always uses `on_surface`. The emergency/error color may be used for error text in both themes.
3. The dark theme passes every text pair.

### 5.3 Typography

Font family `outfit` bundled in `res/font/` (weights 400, 500, 600, 700) declared as a font family resource.

| Style | Size | Weight | Used for |
|-------|------|--------|----------|
| Display | 32sp | 700 | Splash and Welcome title |
| Temperature | 48sp | 600 | Main temperature on Home |
| Headline | 24sp | 600 | Section titles inside content |
| TopBarTitle | 20sp | 600 | Toolbar title |
| CardTitle | 16sp | 600 | Crop, plant and alert names |
| Body | 16sp | 400 | Descriptions, form values, advice |
| BodySmall | 14sp | 400 | Secondary, helper and error text |
| Label | 14sp | 500 | Buttons, tabs, chips, bottom navigation |
| Caption | 12sp | 400 | Timestamps, attribution |

Text uses `sp`; minimum 12sp.

### 5.4 Spacing, shape and sizes (`dimens.xml`, `shapes.xml`)

| Token | Value |
|-------|-------|
| Grid | 8dp. Screen horizontal margin 16dp; gap between sections 24dp; between fields 16dp; between list items 8dp |
| Corner radius | cards 12dp; buttons and chips 24dp; text fields 12dp; images and map 12dp; photo thumbnails 8dp; dialogs 28dp |
| Minimum touch target | 48dp x 48dp |
| Button | height 48dp, radius 24dp, full width in forms. Primary filled, secondary outlined, tertiary text |
| Text field | Material outlined, height 56dp, helper or error text below (14sp) |
| Toolbar | height 64dp, title 20sp |
| Bottom navigation | height 80dp, 4 items, icon 24dp, label 14sp |
| FAB | 56dp; 16dp from the right and 16dp above the bottom bar |
| Chip | height 32dp (touch target 48dp), label 14sp, icon 18dp |
| Card | min height 72dp, padding 16dp, elevation 1dp (light) or tonal (dark) |
| Icons | 24dp in bars and rows; 20dp inline with text; 32dp weather icon; 64dp empty or error illustration; 96dp logo |
| Avatar | 72dp circle |
| Media (declared now, used later) | crop carousel 200dp full width; plant hero 200dp (width minus 32dp, radius 12dp); form thumbnail 72dp; list thumbnail 56dp (radius 8dp); map preview 180dp (Crop Details 160dp); map picker minimum 280dp |

## 6. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-002-01 | Color resources of section 5.1 exist for light and dark with identical names, and the theme attributes are defined. No layout or Kotlin file references a literal color. |
| FR-002-02 | `Theme.AgroClima` extends `Theme.Material3.DayNight.NoActionBar` and is applied application-wide. It follows the system mode by default (user choice arrives with spec 014). |
| FR-002-03 | Outfit is bundled and applied through the theme; the nine text styles of section 5.3 exist as text appearances. |
| FR-002-04 | Dimensions and shape appearances of section 5.4 exist as resources and are used by the component styles. |
| FR-002-05 | Component styles exist and match section 5.4: primary, secondary and tertiary buttons; outlined text field; single-select filter chip (selected state uses `primary_container` and a check icon); card; FAB; toolbar; bottom navigation; tab layout; segmented control; switch row (min height 56dp); dialog (28dp radius); snackbar; avatar. |
| FR-002-06 | The icon inventory of section 7 exists as vector drawables (24dp). Bottom-bar icons from spec 001 are reused, not duplicated. |
| FR-002-07 | Domain enums `Health` and `AlertSeverity` and their UI mappings exist (section 8). |
| FR-002-08 | Reusable state views exist: loading (centered circular progress), empty (64dp icon, short text, optional text button), error (icon, message, retry button). |
| FR-002-09 | Shared string resources of section 9 exist. Time formatters produce `just now`, `{n}m ago`, `{n}h ago`, `{n}d ago` and `Updated {HH:mm}` in the device locale. |
| FR-002-10 | Form helpers: show or clear an error under a `TextInputLayout` with the error icon; a validate-on-focus-loss-and-submit binder; a primary button that disables while invalid and shows inline progress while loading; the `* Required` note; required labels end with ` *`. |
| FR-002-11 | Shared dialogs D-ERROR, D-FORBIDDEN and D-NOTFOUND (the last two navigate back after Accept), and a generic confirm dialog builder (title, body, cancel, confirm, optional destructive confirm in the error color). Owner specs supply their own texts. |
| FR-002-12 | `ErrorUiMapper` converts an `AppError` and a context (screen kind) into a presentation: field errors, dialog D-ERROR, forbidden-and-back, not-found-and-back, session expired (handled by the shell), snackbar message, or cached-data snackbar. It implements the table of section 10. |
| FR-002-13 | Accessibility: all interactive components meet the 48dp touch target; icon-only controls have content descriptions; status never relies on color alone. |
| FR-002-14 | A debug-only gallery screen (debug source set, not exported, started with `adb shell am start`) shows every component and state in the current theme so light and dark can be verified without feature screens. |

## 7. Icon inventory

Material Symbols, outlined style, 24dp, exported as vector drawables (verify the license terms when importing). Names (`ic_` prefix, snake case): `check_circle`, `visibility`, `visibility_off`, `warning`, `error`, `info`, `grass`, `eco`, `home` (outlined and filled, owned by 001), `notifications` (both, 001), `person` (both, 001), `person_add`, `more_vert`, `arrow_back`, `add`, `close`, `search`, `filter_list`, `my_location`, `location_on`, `thermostat`, `umbrella`, `humidity_percentage`, `water_drop`, `wb_sunny`, `lightbulb`, `edit`, `lock`, `logout`, `settings`, `photo_camera`, `delete`. Weather-code icons belong to spec 011.

## 8. Semantic mappings

```kotlin
enum class Health { Healthy, Monitoring, Warning, Emergency }
// Health.fromApi("Healthy"|"Monitoring"|"Warning"|"Emergency"); unknown value -> Warning

enum class AlertSeverity { Low, Medium, High, Critical, Warning }
// fromApi: "low"->Low, "medium"->Medium, "high"->High, "so_high"->Critical,
//          "warning"->Warning, anything else -> Warning
```

| Health | Label | Icon | Status color |
|--------|-------|------|--------------|
| Healthy | Healthy | `check_circle` | healthy |
| Monitoring | Monitoring | `visibility` | monitoring |
| Warning | Warning | `warning` | warning |
| Emergency | Emergency | `error` | emergency |

| AlertSeverity | Label | Icon | Status color |
|---------------|-------|------|--------------|
| Low | Low | `info` | monitoring |
| Medium | Medium | `warning` | warning |
| High | High | `warning` | warning |
| Critical | Critical | `error` | emergency |
| Warning | Warning | `warning` | warning |

`HealthUi` and `SeverityUi` return `@StringRes` label, `@DrawableRes` icon and a theme attribute for the color. A health chip is a small view or binding adapter showing icon (status color) plus label text (`on_surface`).

## 9. Shared strings (English, `strings.xml`)

| Key | Text |
|-----|------|
| `common_accept` / `common_cancel` / `common_delete` / `common_retry` | Accept / Cancel / Delete / Retry |
| `common_required_note` | * Required |
| `validation_required` | %1$s is required |
| `validation_max_chars` | Maximum %1$d characters |
| `error_generic` | Something went wrong. Please try again later. |
| `error_forbidden` | You do not have access to this resource. |
| `error_not_found` | This item no longer exists. |
| `msg_too_many_requests` | Too many requests. Try again later. |
| `msg_session_expired` | Session expired. Log in again. |
| `msg_refresh_failed_cached` | Could not refresh. Showing saved data. |
| `label_updated` | Updated %1$s |
| `health_healthy` / `health_monitoring` / `health_warning` / `health_emergency` | Healthy / Monitoring / Warning / Emergency |
| `severity_low` / `severity_medium` / `severity_high` / `severity_critical` / `severity_warning` | Low / Medium / High / Critical / Warning |
| `time_just_now` | just now |
| `time_minutes_ago` / `time_hours_ago` / `time_days_ago` | %1$dm ago / %1$dh ago / %1$dd ago |
| `cd_navigate_back` / `cd_more_options` | Navigate back / More options |

Spec 001 already owns `nav_home`, `nav_crops`, `nav_alerts`, `nav_profile` and `msg_session_expired` usage; do not redeclare duplicates (move the string here if it exists in 001's file).

## 10. Error presentation (from UI Spec section 9, adjusted by the change registers)

| `ApiErrorKind` | Default presentation |
|----------------|----------------------|
| VALIDATION | Field errors from `details[].field` under matching fields; otherwise D-ERROR |
| INVALID_CREDENTIALS | Screen-specific inline message (owner spec) |
| SESSION_EXPIRED | Nothing here: the shell reacts (spec 001, F-2) |
| FORBIDDEN | D-FORBIDDEN, then navigate back |
| NOT_FOUND | D-NOTFOUND, then navigate back (unless the owner spec handles the code inline, for example `PLANT_CARE_NOT_FOUND`) |
| CONFLICT | Field error (owner spec supplies the message) |
| PAYLOAD_TOO_LARGE | Message "A photo is larger than 5 MB" |
| BUSINESS_RULE | Message from the owner spec by `code` |
| RATE_LIMITED | Snackbar `msg_too_many_requests` |
| SERVER, UNKNOWN, `Network`, `Unexpected` | If cached data exists: snackbar `msg_refresh_failed_cached`; otherwise D-ERROR |

## 11. Open decision

| ID | Decision | Options | Default until decided |
|----|----------|---------|-----------------------|
| OD-002-1 | Button contrast. `#618725` with white text is 4.20:1 | (a) keep the brand color as is; (b) darken the `primary` fill, for example `#5C8023` gives 4.60:1 with white; (c) keep `primary` for brand and graphics and use a darker `primary_button` token for filled buttons | (a), per the UI Spec. Owner to decide before screens are polished |

## 12. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-002-01 | Every color of section 5.1 exists in both `values` and `values-night` with the same names and the stated hex values. No literal color appears in layouts or Kotlin. | Unit test reading the XML plus grep |
| AC-002-02 | A JVM test computes the contrast of the pairs in 5.2 from the resource files and asserts: text pairs listed with 4.5 pass in dark, and in light pass except the documented `on_primary` on `primary` (asserted at least 4.0 while `OD-002-1` is open); border pairs at least 3.0; status colors at least 3.0 on `surface`. | Unit test |
| AC-002-03 | Typography: Outfit weights 400, 500, 600, 700 are bundled, the nine styles exist with the sizes of 5.3 in `sp`, none below 12sp. | Resource review |
| AC-002-04 | The gallery shows every component and state in light and in dark with no clipped text, no hardcoded colors and correct radii and heights (button 48dp, field 56dp, chip 32dp with 48dp target, toolbar 64dp, bottom bar 80dp). | Manual check with screenshots saved in the spec folder |
| AC-002-05 | `Health.fromApi` and `AlertSeverity.fromApi` return the mapped value for every documented input and `Warning` for unknown or empty input. `HealthUi` and `SeverityUi` return the label, icon and color attribute of the tables. | Unit tests |
| AC-002-06 | Health and severity are never shown by color alone: the gallery chip shows icon plus text. | Manual check |
| AC-002-07 | Time formatters: 30 s -> `just now`; 5 min -> `5m ago`; 3 h -> `3h ago`; 2 days -> `2d ago`; `Updated` shows `HH:mm` in the device locale. | Unit tests |
| AC-002-08 | `ErrorUiMapper` returns the presentation of section 10 for each `ApiErrorKind`, `Network` and `Unexpected`, with and without cached data. | Unit tests |
| AC-002-09 | Form helpers: error appears on focus loss and on submit, disappears when corrected, primary button disabled while invalid and shows progress while loading, required labels end with ` *`. | Instrumented test or manual check in the gallery |
| AC-002-10 | D-ERROR, D-FORBIDDEN and D-NOTFOUND show the exact texts of section 9; Accept on the last two triggers the back navigation callback. | Instrumented test |
| AC-002-11 | Accessibility: the Accessibility Scanner (or Espresso accessibility checks) reports no touch-target or missing-description issue on the gallery. | Scanner output |
| AC-002-12 | The shell from spec 001 (toolbar, bottom bar, placeholders) renders with the new theme in both modes. | Manual check |
| AC-002-13 | The gallery activity exists only in the debug source set and is not exported. | Merged manifest review |

## 13. Dependencies

- Upstream: 001.
- Foundation gate for feature work: T-002-01 through T-002-03 (palette/theme, typography and dimensions/shapes). Per D-42, later component, helper, gallery and close-out tasks are not a gate for starting specs 003 and 004; those features use the available resources and own any remaining screen-specific behavior.
- Downstream: every screen spec (003 onward) consumes the shared design system as its tasks become available. 014 adds the theme-mode setting that switches between system, light and dark using this theme.
- Backend: none.

## 14. References

- Constitution: `C-UI-*`, `C-DATA-05`.
- UI Spec sections 2 (tokens), 4 (shared components), 4.7 (dialogs), 4.9 (value mappings), 9 (errors).
- Course guide section 7 ("Tema oscuro y sistema visual"): semantic names, `values-night`, `Theme.Material3.DayNight.NoActionBar`.
- Change registers: UC-12.
