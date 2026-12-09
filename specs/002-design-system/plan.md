# 002 - Design System: Technical Plan

Status: Draft. Read `spec.md` first.

## 1. Approach

Resources first (colors, theme, type, dimens), then component styles, then Kotlin helpers, then the debug gallery that proves everything. Apply the theme to the 001 shell last.

## 2. Resource layout

```text
res/
├── values/        colors.xml  attrs.xml  themes.xml  type.xml  dimens.xml  shapes.xml
│                  styles_components.xml  strings.xml
├── values-night/  colors.xml            (same resource names, dark values)
├── font/          outfit_regular.ttf  outfit_medium.ttf  outfit_semibold.ttf  outfit_bold.ttf
│                  outfit.xml            (font-family)
├── drawable/      ic_*.xml              (vector drawables)
└── layout/        view_state_loading.xml  view_state_empty.xml  view_state_error.xml
                   view_health_chip.xml
debug/             DebugGalleryActivity + layout + manifest overlay (not exported)
```

`values-night/themes.xml` is only added if a Material attribute cannot be expressed through the night colors.

## 3. Kotlin layout

```text
domain/model/   Health.kt  AlertSeverity.kt
ui/common/
  HealthUi.kt  SeverityUi.kt
  StateViews.kt            (bind Loadable<T> to loading/empty/error/content visibility)
  FormExtensions.kt        (error show/clear, validate-on-blur, required label helper)
  ProgressButton.kt        (button with inline progress, disabled while invalid)
  AppDialogs.kt            (error, forbidden, not-found, confirm)
  ErrorUiMapper.kt         (AppError + context -> ErrorPresentation)
  TimeFormatters.kt        (relative time, updated time; clock injectable for tests)
```

## 4. Key decisions

| ID | Decision | Reason |
|----|----------|--------|
| D-002-1 | Status colors as theme attributes (`?attr/colorStatusHealthy`), not direct `@color` references. | Keeps layouts theme-agnostic (C-UI-01, C-UI-02). |
| D-002-2 | Material 3 type scale roles are mapped to the nine app styles (for example Headline -> `textAppearanceHeadlineSmall`, Body -> `textAppearanceBodyLarge`) and the exact sizes and weights are overridden to the spec values. | Components pick the right style without per-view overrides. |
| D-002-3 | Health chip = icon tinted with the status color plus a label in `on_surface`, on `surface_variant` or an outlined container. | Light-theme status colors fail 4.5:1 as text (spec 5.2). |
| D-002-4 | `Health.fromApi` unknown -> `Warning`, same rule as severity. | Conservative default; avoids false reassurance. |
| D-002-5 | `ErrorUiMapper` is a pure function returning a sealed `ErrorPresentation`; Fragments act on it. | Unit-testable without Android. |
| D-002-6 | `TimeFormatters` take a `Clock` and a `Locale`. | Deterministic tests. |
| D-002-7 | The gallery is a separate debug Activity, not a navigation destination. | Cannot leak into release; no shell coupling. |
| D-002-8 | Colors are in `res`, never in Kotlin; the contrast test parses the XML. | Single source of truth and a verifiable palette. |

## 5. Component style plan

| Component | Base | Overrides |
|-----------|------|-----------|
| Primary button | `Widget.Material3.Button` | height 48dp, shape 24dp, label style |
| Secondary button | `Widget.Material3.Button.OutlinedButton` | same size and shape |
| Tertiary button | `Widget.Material3.Button.TextButton` | label color `primary_text` |
| Text field | `Widget.Material3.TextInputLayout.OutlinedBox` | 12dp radius, 56dp height, helper and error 14sp |
| Filter chip | `Widget.Material3.Chip.Filter` | 32dp height with 48dp touch delegate, check icon, `primary_container` when selected |
| Card | `Widget.Material3.CardView.Elevated` | 12dp radius, min height 72dp, 16dp padding |
| Bottom navigation | `Widget.Material3.BottomNavigationView` | 80dp, 14sp label |
| Toolbar | `Widget.Material3.Toolbar` | 64dp, 20sp title |
| Dialog | `ThemeOverlay.Material3.MaterialAlertDialog` | 28dp radius |
| Segmented control | `Widget.Material3.MaterialButtonToggleGroup` | single selection |

Verify each base style name exists in the Material version chosen in 001 (names can change between releases).

## 6. Test strategy

| Target | Type |
|--------|------|
| Palette and contrast (AC-002-01, 02) | JVM test parsing `res/values*/colors.xml` |
| Enums and UI mappers (AC-002-05) | Unit |
| Time formatters (AC-002-07) | Unit with fixed clock and locale |
| `ErrorUiMapper` (AC-002-08) | Unit |
| Form helpers and dialogs (AC-002-09, 10) | Instrumented, hosted by the gallery |
| Visual checks and accessibility (AC-002-04, 06, 11, 12) | Manual with screenshots and Accessibility Scanner |

## 7. Risks

| Risk | Mitigation |
|------|------------|
| Font files unavailable or license unclear | Fall back to the system font and mark `OI-06`; do not block the rest |
| Material style names differ by version | Check the chosen version first; adapt the base style, keep the visual spec |
| Light-theme contrast of brand button (4.20:1) | Open decision `OD-002-1`; tokens isolated so a change touches one resource |
| Icon import drift (filled vs outlined) | One naming rule and the inventory in the spec |

## 8. Out of this plan

Weather icons, map visuals, screen layouts, theme-mode persistence.
