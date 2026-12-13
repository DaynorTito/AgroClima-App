---
id: 011
name: weather-forecast
status: Draft
priority: P0
type: Mobile only (EXISTING endpoints; BD-10 optional)
depends_on: [003, 008]
screens: [Forecast tab of S12, weather block reused by S08]
backend_entries: [BD-10 optional]
---

# 011 - Weather Forecast

## 1. Objective

Show the weather forecast for the user's location and for a crop's location with the Day and Week views, caching, and the mandatory Open-Meteo attribution. The reusable weather block is also used by the Home screen (013).

## 2. Scope

In: forecast repository (user and crop scope), Room cache, `WeatherBlock` components, Forecast tab, value formatting, attribution, cache invalidation hooks, optional weather icons (BD-10).

Out: Home layout (013), alerts (012), calling Open-Meteo from the app (never, C-NET-01).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET users/me/forecast?range=week` | EXISTING | `{ forecast }` for the user's location |
| `GET crops/{id}/forecast?range=week` | EXISTING | same shape for the crop's coordinates; 403, 404 |
| Errors | | 400, 401, `503 WEATHER_PROVIDER_UNAVAILABLE` |

`days` and `range` cannot be combined. The app always requests `range=week` (7 days) and derives the Day view from the first row, so each scope has one cache entry.

`Forecast { location{latitude,longitude}, source, fetchedAt, days, daily[] }`; `daily[]` item: `date` (YYYY-MM-DD), `tempMin?`, `tempMax?`, `precipitationMm?`, `precipitationProbability?`, `humidity?`, and optionally `weatherCode?` (BD-10).

Room: `ForecastCacheEntity(scopeKey, range, json, fetchedAt)` with `scopeKey` = `user` or the crop id.

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-011-01 | `ForecastRepository.observeForecast(scope)` returns the cached forecast as a `Flow`; `refresh(scope)` requests `range=week` and replaces the cache entry. |
| FR-011-02 | `WeatherBlock` shows a segmented control `Day / Week` (default Week), then rows: Day = today's row only; Week = up to 7 rows. |
| FR-011-03 | Row content: date label `Mon, Dec 1` (device locale; the row for the current date is `Today, Dec 1`); `thermostat` icon and visible `Temperature` label with separate Min and Max values in °C (one decimal at most); `umbrella` icon and visible `Precipitation` label with amount in mm and a separately identified chance percentage; `humidity_percentage` icon and visible `Humidity` label with a percentage. A `null` value is shown as an en dash and its icon and label stay. |
| FR-011-04 | Weather icon (32dp) from `weatherCode` when present (table below); no icon and no gap when the field is absent. |
| FR-011-05 | Under the block, always visible: link text "Weather data by Open-Meteo.com" (opens https://open-meteo.com in the browser, `primary_text`, 12sp) and `Updated {HH:mm}` from `fetchedAt` in the device time zone. |
| FR-011-06 | **Forecast tab (S12)**: a pull-to-refresh container with the `WeatherBlock` for the crop scope. It shows no alerts. States: loading, content, error with retry. |
| FR-011-07 | Cached forecast is shown immediately. A failed refresh with a cache shows the snackbar "Could not refresh. Showing saved data."; without a cache it shows the error state; `503 WEATHER_PROVIDER_UNAVAILABLE` follows the same rule. 403 and 404 show D-FORBIDDEN and D-NOTFOUND for crop scope. |
| FR-011-08 | Refresh happens on entering the screen and on pull to refresh. |
| FR-011-09 | Cache invalidation: `ForecastRepository.invalidate(scope)` is called by 015 after a location change (user scope) and by 007 after a crop location change (crop scope). |
| FR-011-10 | The logout cleanup clears the table (Room `clearAllTables` from spec 003). |
| FR-011-11 | The block component is state-driven (`WeatherBlockState`) and has no repository dependency, so 013 can embed it. |

### Weather code mapping (used only when `weatherCode` exists; BD-10)

| Codes | Icon | Label |
|-------|------|-------|
| 0 | `clear_day` | Clear |
| 1, 2, 3 | `partly_cloudy_day` | Partly cloudy or cloudy |
| 45, 48 | `foggy` | Fog |
| 51-57 | `grain` | Drizzle |
| 61-67, 80-82 | `rainy` | Rain |
| 71-77, 85, 86 | `weather_snowy` | Snow |
| 95-99 | `thunderstorm` | Thunderstorm |

Unknown codes show no icon.

## 5. Strings (English)

`weather_segment_day` "Day"; `weather_segment_week` "Week"; `weather_today` "Today, %1$s"; `weather_temp_range` "Temperature: Min %1$s °C, Max %2$s °C"; `weather_precip` "Precipitation: %1$s mm; chance %2$s%%"; `weather_humidity` "Humidity: %1$s%%"; `weather_attribution` "Weather data by Open-Meteo.com"; `weather_updated` "Updated %1$s"; `weather_empty_value` "-". Weather labels `weather_clear`, `weather_partly_cloudy`, `weather_fog`, `weather_drizzle`, `weather_rain`, `weather_snow`, `weather_thunderstorm` as in the table (content descriptions).

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-011-01 | The repository always requests `range=week`, caches one entry per scope and returns it as a Flow. | Unit (MockWebServer, fake DAO) |
| AC-011-02 | Week shows up to 7 rows and Day shows only today's row; the default is Week. | Unit |
| AC-011-03 | Formatting: temperatures with at most one decimal; `Today, ...` only for the current date; locale date format; null values show an en dash. | Unit with fixed clock and locale |
| AC-011-04 | With and without `weatherCode` the row renders correctly; unknown codes show no icon. | Unit |
| AC-011-05 | The attribution link and `Updated {HH:mm}` are always visible when data exists; tapping opens https://open-meteo.com. | Manual plus unit |
| AC-011-06 | Forecast tab uses the crop scope and shows no alerts; pull to refresh works. | Manual |
| AC-011-07 | Offline or 503 with cache shows the cached block and the snackbar; without cache shows the error state; 403 and 404 show the dialogs. | Unit plus manual |
| AC-011-08 | `invalidate(scope)` removes the entry so the next load refetches; verified for user and crop scopes. | Unit |
| AC-011-09 | The block renders in light and dark with 32dp weather icons and correct touch targets for the segmented control. | Manual |
| AC-011-10 | **[BACKEND, optional]** BD-10 returns `weatherCode` as `integer or null` for each daily item. | Backend tests |

## 7. Dependencies and references

Upstream: 003 (database), 008 (tab host). Downstream: 013 (Home), 007 and 015 (invalidation calls). Backend: BD-10 optional.
References: UI Spec 4.8, 4.9, S08, S12 Forecast tab; API guide section 7; constitution `C-NET-12`; change log UC-24.
