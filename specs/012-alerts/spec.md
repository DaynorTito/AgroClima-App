---
id: 012
name: alerts
status: Draft
priority: P1
type: Mobile + Backend (BD-09 new endpoint)
depends_on: [008, 010]
data_dependency: [009]
screens: [S17 Alerts, S18 Alert Detail, Advice tab of S12, bottom-bar badge]
backend_entries: [BD-09]
---

# 012 - Alerts

## 1. Objective

Show climate alerts that the backend computes by comparing the forecast with each plant's environmental limits: an alerts list, an alert detail, the per-crop view, and an unseen badge. Alerts are cached for offline use and "seen" state is kept on the device.

Important data fact: an alert exists only for plants that have limits, and limits come from a linked species (spec 009). In this version alerts are temperature-based. Without linked species nothing is shown; the empty state is correct behavior.

## 2. Scope

In: `AlertsRepository`, Room cache and seen state, S17, S18, Advice tab, badge, title derivation, backend aggregated endpoint (BD-09).

Out: push notifications (016, separate mechanism), alert advice text (no source; the "Recommended action" section is hidden), AI recommendations (`FUTURE`), alert filters beyond All and Unseen, server-side seen state.

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET alerts?range=week&page=&limit=&cropId=` | NEW (BD-09) | `{ source, generatedAt, days, alertCount, alerts:[Alert], pagination }`; `range` or `days` (not both); default `week`; `limit` 1-100 |
| `GET crops/{id}/alerts` | EXISTING | not used by the app once BD-09 exists |

`Alert`: `id` (deterministic string), `cropId`, `cropName`, `plantId`, `plantName`, `date` (YYYY-MM-DD), `metric` (`tempMin`, `tempMax`, `humidity`, `precipitationMm`), `condition` (`below_minimum`, `above_maximum`), `observed`, `limit`, `unit` (`C`, `%`, `mm`), `severity` (`warning` today), `message`. Sorted by `date` ascending, then plant name.

Room: `AlertCacheEntity` (all `Alert` fields plus `generatedAt`, `fetchedAt`) and `SeenAlertEntity(alertId, seenAt)`.

Domain `Alert(..., severity: AlertSeverity, seen: Boolean, generatedAt: Instant)` where `seen` comes from joining the two tables.

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-012-01 | `AlertsRepository.observeAlerts(filter)` joins cache and seen state; `refresh()` loads every page of `GET alerts?range=week` (limit 100) and replaces the cache in one transaction, so resolved alerts disappear. |
| FR-012-02 | Title derivation (strings): `tempMin` + `below_minimum` "Low temperature expected"; `tempMax` + `above_maximum` "High temperature expected"; `humidity` + `below_minimum` "Low humidity expected"; `humidity` + `above_maximum` "High humidity expected"; `precipitationMm` + `below_minimum` "Low rainfall expected"; `precipitationMm` + `above_maximum` "Heavy rainfall expected"; unknown pair "Weather alert". |
| FR-012-03 | Description = backend `message` when non-blank; otherwise `{plantName}: {observed}{unit} on {date} (limit {limit}{unit})`. Severity = `AlertSeverity.fromApi(severity)` (unknown -> Warning). |
| FR-012-04 | **S17 (root tab)**: toolbar title "Alerts"; chips All and Unseen (client filter); rows with leading severity icon, title, `{severity label} - {crop name} - {relative time}` (relative time from `generatedAt`) and an unseen dot when not seen. Order as delivered (date ascending). Pull to refresh. Empty state: icon and "No alerts. Your crops look fine." |
| FR-012-05 | Tapping a row marks it seen (`SeenAlertEntity` upsert) and opens S18 with the alert id. |
| FR-012-06 | **S18**: toolbar back arrow, title "Alert". Content: title (Headline), severity chip (icon + label), crop line with `grass` icon (tappable, opens S12), plant name, date, description, line "Detected {observed}{unit}, limit {limit}{unit}", created caption (relative), button "Go to crop" (opens S12). The "Recommended action" section is hidden (no advice in the contract). The alert is read from Room by id; if it is not cached the screen refreshes once, and if it is still missing it shows D-NOTFOUND. |
| FR-012-07 | **Badge** on the Alerts bottom-bar item: count of unseen alerts, hidden when 0, "9+" above 9; it updates live from Room. |
| FR-012-08 | **Advice tab (S12)**: lists the cached alerts of that crop (same row layout, tap opens S18); pull to refresh calls `refresh()`. Empty state: icon `check_circle` and "No active alerts. Your crop conditions are fine." |
| FR-012-09 | Offline: lists show cached alerts with `Updated {time}`; failed refresh shows the snackbar "Could not refresh. Showing saved data."; no cache shows the error state. |
| FR-012-10 | Seen housekeeping: rows in `SeenAlertEntity` whose alert date is older than 30 days (or no longer cached for 30 days) are deleted on refresh. Logout clears both tables (spec 003). |
| FR-012-11 | **[BACKEND]** BD-09: aggregated endpoint with `cropId`, `cropName` and deterministic ids, as in the register. |

## 5. Strings (English)

`alerts_title` "Alerts"; `alerts_chip_all` "All"; `alerts_chip_unseen` "Unseen"; `alerts_empty` "No alerts. Your crops look fine."; `alerts_row_meta` "%1$s - %2$s - %3$s"; `alert_title_screen` "Alert"; `alert_title_temp_low` "Low temperature expected"; `alert_title_temp_high` "High temperature expected"; `alert_title_humidity_low` "Low humidity expected"; `alert_title_humidity_high` "High humidity expected"; `alert_title_rain_low` "Low rainfall expected"; `alert_title_rain_high` "Heavy rainfall expected"; `alert_title_unknown` "Weather alert"; `alert_description_fallback` "%1$s: %2$s%3$s on %4$s (limit %5$s%3$s)"; `alert_detected` "Detected %1$s%3$s, limit %2$s%3$s"; `alert_go_to_crop` "Go to crop"; `alert_crop_empty` "No active alerts. Your crop conditions are fine."; `badge_overflow` "9+".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-012-01 | Refresh loads all pages and replaces the cache atomically; an alert that disappears from the server disappears locally. | Unit (MockWebServer, fake DAO) |
| AC-012-02 | Every metric and condition pair yields the title of FR-012-02; unknown pairs yield "Weather alert". | Unit |
| AC-012-03 | Blank `message` falls back to the composed text; non-blank `message` is shown as is. | Unit |
| AC-012-04 | `severity: "warning"` and unknown values map to Warning. | Unit |
| AC-012-05 | S17 shows icon, title, meta line and unseen dot; the Unseen chip filters; order follows the data. | Unit plus manual |
| AC-012-06 | Tapping a row marks it seen and opens S18; the dot disappears and the badge decreases. | Unit plus manual |
| AC-012-07 | Badge shows nothing at 0, the number from 1 to 9 and "9+" above 9. | Unit |
| AC-012-08 | S18 shows every element of FR-012-06, hides recommended action, opens S12 from the crop line and from "Go to crop", and handles a missing alert with refresh then D-NOTFOUND. | Unit plus manual |
| AC-012-09 | Advice tab shows only the crop's alerts and the empty text when none. | Unit plus manual |
| AC-012-10 | Offline shows cached alerts with `Updated {time}`; failures follow FR-012-09. | Manual plus unit |
| AC-012-11 | Seen housekeeping removes only rows older than 30 days. | Unit |
| AC-012-12 | **[BACKEND]** `GET alerts` returns deterministic ids (same inputs, same id), `cropId` and `cropName`, correct sorting and pagination, rejects `days` combined with `range`, and works with zero alerts. | Backend tests |
| AC-012-13 | End to end: with a plant linked to a species that has temperature limits and a forecast that crosses a limit, the alert appears in S17, S18, the Advice tab and the badge. | Manual demo with the owner's test data |

## 7. Dependencies and references

Upstream: 008 (tab host), 010 (plants), 009 (data that makes alerts exist). Downstream: 013 (Home alerts section), 016 (deep link to S18). Backend: BD-09.
Fallback if BD-09 slips: implement an `AlertsRemoteDataSource` that aggregates `GET crops/{id}/alerts?range=week` over `GET crops`, behind the same interface (record in the plan).
References: UI Spec S17, S18, S12 Advice tab, 4.2 badge, 4.9; API guide sections 5 and 7 (alerts); register BD-09; decision log D-12, D-25; change log UC-02, UC-03, UC-04, UC-21.
