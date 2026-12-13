---
id: 013
name: home-dashboard
status: Draft
priority: P1
type: Mobile only (composes other specs)
depends_on: [007, 011, 012]
screens: [S08 Home]
backend_entries: []
---

# 013 - Home Dashboard

## 1. Objective

Give the farmer a single start screen: where they are, today's weather and the next days, the alerts that need attention and their most recent crops. Each section loads independently from its own repository and works from cached data.

## 2. Scope

In: S08 layout and ViewModel, composition of existing repositories and components, section empty and error states, navigation shortcuts.

Out: any new endpoint or repository logic (owned by 003, 007, 011, 012).

## 3. Data sources

| Section | Source |
|---------|--------|
| Location line | `UserRepository.observeProfile` (003) refreshed with `refreshProfile()` |
| Weather | `ForecastRepository` user scope (011), `WeatherBlock` |
| Alerts | `AlertsRepository` (012), up to 3 unseen |
| My crops | `CropRepository` recent query: `GET crops?limit=3&sort=-lastUpdated`, rendered from Room (007) |

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-013-01 | Toolbar (root tab, no back arrow): logo and "AgroClima". Content scrolls; the screen supports pull to refresh. |
| FR-013-02 | Location line: `location_on` icon and `{city}, {country}`; when either is missing use the available part; when both are missing use the coordinates with 2 decimals; when no profile is cached the line is hidden. |
| FR-013-03 | **Today card**: weather icon (when available), the main temperature in the Temperature style (48sp) labeled "High" and showing today's `tempMax`, a caption "Low: {tempMin} °C", and the details row with visible "Precipitation" and "Humidity" labels. Missing values show an en dash. Decision D-34: the UI Spec does not say which value is "the" temperature; `tempMax` is used until the owner decides otherwise. |
| FR-013-04 | **Next days**: section title "Next days", the Day/Week segmented control (default Week) and the rows from `WeatherBlock`. Day shows only today's row; Week shows days 2 to 7 below the Today card (up to 6 rows). Attribution and `Updated {HH:mm}` below the section. |
| FR-013-05 | **Alerts section**: title "Alerts" with the text button "See all" (switches to the Alerts tab) and up to 3 unseen alerts (severity icon, title, `{severity} - {crop name}`); tapping a row opens S18. Empty: "No alerts. Your crops look fine." |
| FR-013-06 | **My crops section**: title "My crops" with "See all" (switches to the Crops tab) and up to 3 rows (health icon, crop name, health label); tapping opens S12. Empty: "You have no crops yet" with the button "Create your first crop" opening S10. |
| FR-013-07 | Pull to refresh refreshes profile, forecast, alerts and recent crops in parallel. Each section shows its own loading, cached content or error; one failing section never blocks the others. |
| FR-013-08 | Cached content shows immediately. When any refresh fails and cache exists, show the snackbar "Could not refresh. Showing saved data." once per refresh attempt. |
| FR-013-09 | After login or app start with a session, Home triggers the refreshes on first entry and then only on pull to refresh or when returning from another screen after more than 5 minutes (value adjustable). |
| FR-013-10 | State survives rotation; the selected Day/Week persists for the session. |

## 5. Strings (English)

`home_next_days` "Next days"; `home_alerts_title` "Alerts"; `home_crops_title` "My crops"; `home_see_all` "See all"; `home_today_low` "Low: %1$s °C"; `home_temperature` "High: %1$s °C"; `home_alerts_row_meta` "%1$s - %2$s"; reuse `alerts_empty`, `crops_empty`, `crops_empty_action`, weather strings.

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-013-01 | Location line follows the four cases of FR-013-02. | Unit |
| AC-013-02 | Today card shows `tempMax` at 48sp, the low caption and details, with dashes for null values. | Unit plus manual |
| AC-013-03 | Day shows only today's row; Week shows up to 6 further days; default Week. | Unit |
| AC-013-04 | Attribution and `Updated {HH:mm}` are visible whenever forecast data is shown. | Manual |
| AC-013-05 | The alerts section shows at most 3 unseen alerts; "See all" selects the Alerts tab; a row opens S18; empty text matches. | Unit plus manual |
| AC-013-06 | The crops section shows at most 3 crops ordered by `-lastUpdated`; "See all" selects the Crops tab; a row opens S12; empty state opens S10. | Unit plus manual |
| AC-013-07 | A failure in one section keeps the others visible; the cached-data snackbar appears once per refresh. | Unit |
| AC-013-08 | Pull to refresh triggers the four refreshes in parallel. | Unit |
| AC-013-09 | With airplane mode and a populated cache, Home renders every section from cache. | Manual |
| AC-013-10 | Rotation keeps the Day/Week selection and scroll position. | Manual |
| AC-013-11 | Light and dark renderings have no clipped text or hardcoded colors. | Manual |

## 7. Dependencies and references

Upstream: 003, 007, 011, 012. Downstream: none.
References: UI Spec S08; constitution `C-ARCH-11`, `C-DATA-05`; decision log D-34 (to be confirmed); change log UC-02, UC-04.
