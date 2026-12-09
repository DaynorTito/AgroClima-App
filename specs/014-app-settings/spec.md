---
id: 014
name: app-settings
status: Draft
priority: P0 (theme) / P1 (alerts preference sync)
type: Mobile + Backend (BD-02)
depends_on: [002, 003]
screens: [S22 Settings]
backend_entries: [BD-02]
---

# 014 - App Settings

## 1. Objective

Offer the settings that exist in this version: the theme mode (system, light, dark) stored in DataStore, the "Receive weather alerts" preference synchronized with the backend with reliable retries (WorkManager), app information and data attributions.

## 2. Scope

In: S22, DataStore keys, theme application at startup, `AlertPreferencesRepository` (shared with the Profile switch in 015), `PreferenceSyncWorker`, "Data sources" dialog, backend preference changes (BD-02).

Out: minimum urgency, "forecast worsens" and "forecast improves" rows (hidden, decision D-20; they stay in the API contract), notification permission and push (016, hooks only), SharedPreferences (removed, D-23).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET users/me/alert-preferences` | EXISTING | `{ preferences:{ alerts, notifyOnImprovement, notifyOnWorsening, minUrgency } }` |
| `PATCH users/me/alert-preferences` | NEW (BD-02) | partial body; omitted fields unchanged; at least one field; unknown fields 400 |
| `PUT users/me/alert-preferences` | EXISTING | not used by the app (resets omitted fields to defaults) |

DataStore keys (`C-DATA-03`): `theme_mode` (String `system`, `light`, `dark`; default `system`), `alerts_enabled` (Boolean; default true), `prefs_dirty` (Boolean; default false). No keys are created for the hidden settings.

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-014-01 | S22 sections: Appearance (row "Theme" with the current value, opens a single-choice dialog System default, Light, Dark), Notifications (switch "Receive weather alerts"), Info (read-only "App version" from `BuildConfig.VERSION_NAME`; row "Data sources"). Each change saves immediately; there is no Save button. |
| FR-014-02 | Theme: writing `theme_mode` applies `AppCompatDelegate.setDefaultNightMode` (follow system, no, yes) immediately. At application start the stored mode is applied before the first Activity is created using one bounded blocking read (maximum 200 ms, falling back to system default). `theme_mode` survives logout (spec 003 cleaner). |
| FR-014-03 | Alerts switch: write `alerts_enabled` and set `prefs_dirty = true` first, then call `PATCH users/me/alert-preferences { alerts }`. Success: `prefs_dirty = false`, snackbar "Preferences updated". Failure: keep the local value, snackbar "Could not sync preferences. Saved on this device.", and enqueue `PreferenceSyncWorker`. |
| FR-014-04 | `PreferenceSyncWorker` (unique work `preference-sync`, constraint network, exponential backoff from 30 s, maximum 5 attempts): when `prefs_dirty` is true, sends `PATCH` with the current `alerts_enabled`; success clears the flag and returns success; network, 5xx -> retry; 400 -> failure and flag cleared with a log entry without data; 401 session errors -> failure (session flow runs). If `prefs_dirty` is already false it returns success without a call. |
| FR-014-05 | Pending sync is also resumed at every app start: if `prefs_dirty` is true, enqueue the worker (keep existing work). |
| FR-014-06 | Opening S22 refreshes the server value with `GET users/me/alert-preferences` when `prefs_dirty` is false and updates `alerts_enabled`; when `prefs_dirty` is true the local value wins. |
| FR-014-07 | When the user turns the switch on, a `NotificationPermissionHandler` (provided by 016, no-op while `FeatureFlags.PUSH` is false) is invoked before the PATCH. |
| FR-014-08 | "Data sources" opens a dialog listing: "Weather data by Open-Meteo.com", "Species data: FAO ECOCROP (CC BY 4.0)", "Map data: OpenStreetMap contributors via OpenFreeMap" (wording to be verified against each provider's attribution requirements at implementation time). |
| FR-014-09 | `AlertPreferencesRepository` exposes `observeAlertsEnabled()` and `setAlertsEnabled(Boolean)` and is the only code that touches `alerts_enabled`, `prefs_dirty` and the preferences endpoints (used by S22 and S19). |
| FR-014-10 | **[BACKEND]** BD-02: `PATCH users/me/alert-preferences`; `alerts` removed from `PATCH users/me`; `Profile.alerts` becomes a read-only mirror of the same stored value. |
| FR-014-11 | Logout cleanup clears `alerts_enabled` and `prefs_dirty`, cancels `preference-sync`, and keeps `theme_mode`. |

## 5. Strings (English)

`settings_title` "Settings"; `settings_section_appearance` "Appearance"; `settings_theme` "Theme"; `settings_theme_system` "System default"; `settings_theme_light` "Light"; `settings_theme_dark` "Dark"; `settings_section_notifications` "Notifications"; `settings_alerts_switch` "Receive weather alerts"; `settings_section_info` "Info"; `settings_app_version` "App version"; `settings_data_sources` "Data sources"; `settings_prefs_updated` "Preferences updated"; `settings_prefs_sync_failed` "Could not sync preferences. Saved on this device."; `settings_data_sources_open_meteo` "Weather data by Open-Meteo.com"; `settings_data_sources_ecocrop` "Species data: FAO ECOCROP (CC BY 4.0)"; `settings_data_sources_map` "Map data: OpenStreetMap contributors via OpenFreeMap".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-014-01 | Choosing each theme option applies it immediately and persists after restarting the app; System default follows the device. | Manual plus instrumented |
| AC-014-02 | The theme is applied before the first screen draws (no light flash in dark mode) and startup never blocks longer than 200 ms on the read. | Manual plus unit (timeout fallback) |
| AC-014-03 | Switching alerts writes the local value and the dirty flag first, then calls `PATCH` with only `alerts`; success clears the flag and shows "Preferences updated". | Unit (MockWebServer) |
| AC-014-04 | A failed PATCH keeps the local value, shows the sync-failed snackbar and enqueues the unique worker. | Unit |
| AC-014-05 | Worker results: success when the call returns 200 or the flag is already clear; retry for network and 5xx; failure for 400 and 401; flag cleared only on success or 400. | Unit |
| AC-014-06 | The worker is resumed at app start when the flag is set and not duplicated when already scheduled. | Unit |
| AC-014-07 | Opening S22 pulls the server value when not dirty and never overwrites a dirty local value. | Unit |
| AC-014-08 | Minimum urgency, worsens and improves rows are not shown anywhere in the app. | Review |
| AC-014-09 | App version equals `BuildConfig.VERSION_NAME` ("1.0"); "Data sources" lists the three attributions. | Manual |
| AC-014-10 | Logout keeps `theme_mode` and removes the rest. | Unit plus instrumented |
| AC-014-11 | **[BACKEND]** `PATCH users/me/alert-preferences` updates only given fields, rejects an empty body and unknown fields with 400, and `PATCH users/me` rejects `alerts` with 400; `GET users/me` still returns `alerts`. | Backend tests |
| AC-014-12 | S22 renders in light and dark with 56dp minimum switch row height and correct text styles. | Manual |

## 7. Dependencies and references

Upstream: 002, 003. Downstream: 015 (Profile switch), 016 (permission hook).
References: UI Spec S22, 7.2; API guide section 4 (alert preferences); constitution `C-DATA-03`, `C-BG-*`; register BD-02; decision log D-09, D-13, D-20; change log UC-17.
