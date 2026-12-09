---
id: 016
name: push-notifications
status: Blocked (Firebase configuration pending, OI-03)
priority: P2
type: Backend (new) + Mobile
depends_on: [012, 014]
backend_entries: [BD-11]
feature_flag: FeatureFlags.PUSH
open_items: [OI-03, OI-11]
---

# 016 - Push Notifications

## 1. Objective

Notify the farmer about new weather alerts even when the app is closed. Push is a separate mechanism from the alert list: the server decides and sends; the alerts list (012) is what the app pulls and caches. Tapping a notification opens the alert detail.

## 2. Scope

In: Firebase Cloud Messaging client setup, notification channel, permission flow, token registration and removal, token sync with WorkManager, notification display, deep link to S18, backend device registration, daily evaluation job, de-duplication and sending.

Out: per-user notification schedules, notification preferences beyond the master alerts switch, severity levels, rich notifications, topics.

Status: documented and specified so it can be built as soon as the Firebase project and service credentials exist. Until then `FeatureFlags.PUSH` stays false and the app builds without Firebase files.

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `POST users/me/devices` | NEW (BD-11) | `{ token, platform: "android" }` -> `201 { device:{ id } }`; upsert by token (a token already registered to another user is reassigned to the caller) |
| `DELETE users/me/devices/{deviceId}` | NEW (BD-11) | `204` |

Push payload (data message): `type = "alert"`, `alertId`, `cropId`, `title`, `body`. Text is built by the server in English.

DataStore keys (added here): `device_id` (String?), `push_token` (String?, device-local copy, cleared on logout), `push_registered` (Boolean).

## 4. Functional requirements

### Mobile

| ID | Requirement |
|----|-------------|
| FR-016-01 | With the flag on: Firebase Messaging dependency and Google services plugin are configured; `google-services.json` is supplied locally and ignored by Git (`C-SEC-02`); the repository documents where to place it. |
| FR-016-02 | A notification channel `weather_alerts` ("Weather alerts") is created at startup (API 26+; minSdk 29 so always). |
| FR-016-03 | `NotificationPermissionHandler` real implementation: on Android 13+ request `POST_NOTIFICATIONS` when the user turns "Receive weather alerts" on (S22 and S19). If denied, the preference is still saved but a snackbar "Notifications are blocked in system settings." explains it; the user is not nagged again in the same session. Below Android 13 nothing is requested. |
| FR-016-04 | `AgroClimaMessagingService.onNewToken` stores the token and enqueues `DeviceTokenSyncWorker`. After login (post-login hook from 003) the current token is fetched and the worker is enqueued. |
| FR-016-05 | `DeviceTokenSyncWorker` (unique work `device-token-sync`, network constraint, exponential backoff from 30 s, maximum 5 attempts): `POST users/me/devices` with the current token; success stores `device_id` and sets `push_registered`; network and 5xx -> retry; 400 -> failure; 401 session -> failure. |
| FR-016-06 | The registration is only attempted while `alerts_enabled` is true. Turning the preference off deletes the device record (`DELETE`, best effort with the same worker pattern). Turning it on registers again. |
| FR-016-07 | Logout (logout hook from 003): best-effort `DELETE users/me/devices/{device_id}`, then local push data is cleared. If the call fails the backend rule "token reassigned on registration" protects the next user of the same device. |
| FR-016-08 | `onMessageReceived` builds a notification from the data payload (title, body) on the `weather_alerts` channel; the tap `PendingIntent` opens `MainActivity` with the deep link `agroclima://alert/{alertId}` which navigates to S18 (adding the back stack Home > Alerts > Alert). If no session exists the app opens Welcome. |
| FR-016-09 | S18 opened by deep link loads the alert from Room, refreshing once when missing (spec 012 FR-012-06). |
| FR-016-10 | Notifications are shown even when the app is in the foreground. |
| FR-016-11 | The logout cleaner cancels `device-token-sync` and clears the three keys. |

### Backend [BACKEND]

| ID | Requirement |
|----|-------------|
| FR-016-12 | `devices` table (`id`, `userId`, `token` unique, `platform`, `createdAt`, `lastSeenAt`); `POST` upserts by token and reassigns it to the caller; `DELETE` only for the owner. |
| FR-016-13 | Daily job: time and time zone from configuration (`ALERT_PUSH_TIME`, `ALERT_PUSH_TZ`; suggested defaults `07:00` and `America/La_Paz`, `OI-11`). For each user with `alerts = true` and at least one device: evaluate `range=week` alerts, send one push per alert key not yet notified. |
| FR-016-14 | `alert_notifications(userId, alertKey, sentAt)` prevents resending; keys are the deterministic alert ids of BD-09. |
| FR-016-15 | Sending through Firebase Admin SDK or the FCM HTTP v1 API; tokens reported invalid are deleted; credentials come from environment variables only. |
| FR-016-16 | The job is idempotent for a day: running twice sends nothing new. A single failing user or device never aborts the run. |

## 5. Strings (English)

`notif_channel_name` "Weather alerts"; `notif_channel_description` "Alerts about weather conditions that affect your crops"; `notif_blocked` "Notifications are blocked in system settings."

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-016-01 | With the flag off the app builds and runs without `google-services.json`; with it on and the file present, the app initializes Firebase. | Build checks |
| AC-016-02 | `google-services.json` is ignored by Git and absent from the repository history. | Review |
| AC-016-03 | On Android 13+ turning the preference on requests the permission; denial saves the preference and shows the blocked snackbar once; below Android 13 no request is made. | Manual on API 33+ and API 29 |
| AC-016-04 | A new token or a login enqueues one unique sync work; success stores `device_id`; failures follow FR-016-05. | Unit |
| AC-016-05 | Turning the preference off removes the device; turning it on registers again. | Unit plus manual |
| AC-016-06 | Logout calls DELETE best effort and clears local push data even when the call fails. | Unit |
| AC-016-07 | A data message produces a notification with the payload text; tapping it opens S18 for that alert (with Home and Alerts below it in the back stack); without session it opens Welcome. | Manual with a test message |
| AC-016-08 | **[BACKEND]** `POST users/me/devices` upserts by token, reassigns ownership and rejects invalid bodies with 400; `DELETE` is owner-only. | Backend tests |
| AC-016-09 | **[BACKEND]** The daily job sends one push per new alert key, never repeats a key, respects `alerts = false`, deletes invalid tokens and keeps running when one send fails. | Backend tests with a fake sender |
| AC-016-10 | **[BACKEND]** Schedule time and time zone are configurable and credentials are read only from the environment. | Review plus test |
| AC-016-11 | End to end on a device: a real alert for a test crop produces a push at the scheduled time and the tap opens its detail. | Manual demo |

## 7. Dependencies and references

Upstream: 012 (alert ids, S18), 014 (preference, permission hook), 003 (hooks, cleaners). Backend: BD-11 and BD-09.
References: UI Spec S03, S19, S22 (device registration notes); register BD-11; decision log D-18, D-19, OI-03, OI-11; change log UC-19.
