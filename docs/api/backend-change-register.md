# Backend Change Register

Purpose: single list of every backend change that AgroClima needs beyond `AgroClima API Client Integration Guide`. The backend lives in a separate repository; an implementation agent working there uses this file as its task list. The mobile specs cite entries as `BD-xx`.

Status values: `Proposed` -> `Accepted` (owner agreed) -> `Implemented` (merged in backend) -> `Verified` (mobile integration checked).

Backend repository inspection: NOT done. The backend repository was not available to the spec author. Stack, database, ORM and JWT lifetime are unknown (`OI-01`, `OI-02`). The API guide only suggests a JavaScript service with `src/routes`, `src/validators`, `src/controllers`, `src/presenters`, `src/middlewares`, `src/services`, `src/docs/swaggerSpec.js` and Cloudinary for photos; treat that as unconfirmed. The first backend task is therefore `BD-00`.

Every contract change must also update the Swagger spec (`src/docs/swaggerSpec.js`) and the API guide.

| ID | Title | Type | Priority | Status | Mobile specs |
|----|-------|------|----------|--------|--------------|
| BD-00 | Inspect the backend repository and record stack, DB, ORM, JWT lifetime, deployment | Task | P0 | Proposed | 001, 003 |
| BD-01 | `null` clears optional text fields in PATCH | MODIFY | P0 | Accepted | 007, 010, 013 |
| BD-02 | Single source for alert preferences; partial PATCH | MODIFY | P1 | Accepted | 014, 013 |
| BD-03 | `SESSION_EXPIRED` error code | MODIFY | P0 | Accepted | 001, 003 |
| BD-04 | `POST /crops/{cropId}/plants` returns created plants | MODIFY | P0 | Accepted | 010 |
| BD-05 | Crop `role`, `photos` and list thumbnail | MODIFY | P0 | Accepted | 007, 008 |
| BD-06 | Crop photos and a shared `Photo` schema | NEW | P1 | Accepted | 006, 007, 008 |
| BD-07 | Species catalog and search | NEW | P1 | Accepted | 009 |
| BD-08 | Plant care endpoint and requirement auto-fill | NEW | P1 | Accepted | 009, 010, 012 |
| BD-09 | Aggregated alerts endpoint | NEW | P1 | Accepted | 012, 013 |
| BD-10 | `weatherCode` in forecast days | MODIFY | P2 | Proposed | 011 |
| BD-11 | Device registration, scheduled alert push | NEW | P2 | Accepted (Firebase pending) | 016 |
| BD-12 | Password recovery | NEW | P2 | Accepted (email provider pending) | 017 |
| BD-13 | Plant thumbnail in crop plant lists | MODIFY | P1 | Accepted | 010 |

---

## BD-00 Inspect the backend repository

Record in `docs/architecture/backend-baseline.md` (in the backend repo or copied here): runtime and framework, database and ORM, migration tool, how JWTs are signed and their lifetime, rate-limit configuration, Cloudinary configuration, environment variables, deployment target, test setup. Do not assume any of it. Resolves `OI-01` and `OI-02`.

## BD-01 `null` clears optional text fields

- Endpoints: `PATCH /users/me` (`city`, `country`), `PATCH /crops/{cropId}` (`description`), `PATCH /plants/{plantId}` (`description`).
- Change: today `null` is treated as absent. New rule: an omitted field leaves the value unchanged; an explicit `null` clears it; a response then shows `null`. Other fields keep their rules (`speciesId` and `environmentRequirements` already accept `null`).
- Validation: names and other required fields still reject `null`.
- Mobile behavior: the client never sends `""` to clear a field; it sends `null` (spec 001 PATCH helper).
- Tests: omitted -> unchanged; `null` -> cleared and returned as `null`; `null` on a required field -> 400.

## BD-02 Alert preferences: single source of truth

- `GET /users/me/alert-preferences` and `PUT` keep their shape.
- Add `PATCH /users/me/alert-preferences`: partial body with any of `alerts`, `notifyOnImprovement`, `notifyOnWorsening`, `minUrgency`; omitted fields are unchanged (no reset to defaults); at least one field required; unknown fields rejected with 400.
- `PATCH /users/me` no longer accepts `alerts` (returns 400 for it).
- `Profile.alerts` stays in `GET /users/me` as a read-only view of the same stored value. `POST /users` still accepts `alerts` as the initial value.
- Note: in this version the app only exposes the master `alerts` switch (decision D-20: the three other settings are hidden). Fields remain in the contract.

## BD-03 `SESSION_EXPIRED`

- When a JWT is syntactically valid but expired: `401` with `error.code = "SESSION_EXPIRED"`.
- Missing or malformed token keeps `UNAUTHORIZED`. `INVALID_CREDENTIALS` is unchanged (login, current password).
- Mobile treats `SESSION_EXPIRED` and `UNAUTHORIZED` on authenticated calls identically (spec 001), so the app works before this entry is implemented.

## BD-04 Created plants in the bulk response

- Endpoint: `POST /crops/{cropId}/plants`.
- Keep the existing `crop` object. Add top-level `plants`: array with one item per created plant, in the same order as the request: `{ id, name, type, health, cropId }`.
- Meaning of `crop.plants` stays "IDs of the plants of the crop" and the guide must say so explicitly (the guide and the UI Spec currently disagree about whether it lists only created plants).
- Mobile uses `plants[i]` to attach photos to the plant created from request item `i`.

## BD-05 Crop role, photos and thumbnail

- `CropDetail` adds `role: "owner" | "member"` and `photos: Photo[]`.
- `CropSummary` adds `thumbnailUrl: string | null` (first photo by creation order, or `null`) and `createdAt: ISODateTime`.
- `createdAt` is required so the mobile client can preserve the `createdAt`/`-createdAt` sort order from its Room cache while offline.
- `Photo` schema: see BD-06.

## BD-06 Crop photos and the shared `Photo` schema

- `Photo`: `{ id: UUID, url: string, createdAt: ISODateTime }`. The same schema is used by plants and crops. Confirm that plant photos already return these fields; adjust if they differ (risk R-3).
- `POST /crops/{cropId}/photos`: owner only; multipart field `photos`, 1 to 5 files, JPEG or PNG, up to 5 MiB each, up to 20 photos per crop. `201` -> `{ message, error: null, photos: Photo[] }`. Errors identical to the plant photo endpoint: 400, 401, 403, 404, 413, 422, 502, 503.
- `DELETE /crops/{cropId}/photos/{photoId}`: owner only; `204`.
- Deleting a crop deletes its photos (also in Cloudinary). Reuse the plant photo storage service.
- The default placeholder image is purely client-side; the backend never returns a placeholder.

## BD-07 Species catalog and search

Data source decision (see analysis): own `species` table seeded from FAO ECOCROP (license CC BY 4.0, attribution required) plus team-curated aliases and notes. No external API is called at runtime.

- Table `species`: `id` (string slug, for example `solanum-tuberosum`), `commonName` (English), `scientificName`, `category` (nullable), `aliases` (list of search aliases in any language, for example `papa`), `temperatureMinC`, `temperatureMaxC`, `humidityMinPercent`, `humidityMaxPercent`, `precipitationMinMm`, `precipitationMaxMm` (all nullable), `wateringIntervalDays` (nullable), `sunlight` (nullable text), `notes` (nullable text), `source` (text, required), `sourceRef` (nullable), `license` (text).
- Seed (initial 10): potato (*Solanum tuberosum*), quinoa (*Chenopodium quinoa*), maize (*Zea mays*), barley (*Hordeum vulgare*), faba bean (*Vicia faba*), oca (*Oxalis tuberosa*), wheat (*Triticum aestivum*), onion (*Allium cepa*), tomato (*Solanum lycopersicum*), carrot (*Daucus carota*). Spanish aliases: papa, patata, quinua, maiz, cebada, haba, oca, trigo, cebolla, tomate, zanahoria. Scientific names must be checked against ECOCROP.
- Seeding rule: numeric requirement fields are filled ONLY from verified source data. Anything not verified stays `null`. Nothing is invented or estimated. Humidity and daily precipitation have no ECOCROP equivalent (ECOCROP gives annual precipitation) and stay `null` unless a cited source is added. The temperature mapping rule (use survival limits rather than optimum limits for alert thresholds) is decided after the dataset columns are inspected and written in the spec 009 plan.
- `GET /species/search?q=&page=&limit=`: Bearer required; `q` 2-100 characters; matches common name, aliases and scientific name (case and accent insensitive); `limit` 1-100, default 20. `200` -> `{ message, error: null, species: [{ id, commonName, scientificName, category }], pagination }`. `400 VALIDATION_ERROR` for an invalid query.
- Open: seed values are loaded by the team from ECOCROP (`OI-10`).
- Runtime database note: after Sequelize synchronization, startup checks that `plants.species_id` and `species.id` share `utf8mb4_unicode_ci`, changing only mismatched columns. This prevents MySQL association queries from failing when `AUTO_MIGRATE=false`; the local plant-to-species count join succeeds after alignment.

## BD-13 Plant thumbnail in crop plant lists

- Extend `GET /crops/{cropId}/plants` with `thumbnailUrl: string | null`.
- The URL is the earliest uploaded photo for that plant, ordered by `uploadedAt` then photo ID. Return `null` when the plant has no photos.
- Keep `GET /plants` unchanged. The crop plant list uses the thumbnail for its 56dp row image; plant details continue to use the complete `photos` array.
- Update Swagger and the API guide with the field.

## BD-08 Plant care and requirement auto-fill

- Linking: when `speciesId` is sent in `POST /crops/{cropId}/plants` (per item) or `PATCH /plants/{plantId}`, the backend validates that it exists in `species`; unknown -> `400 VALIDATION_ERROR` with detail `speciesId`. It then copies the species' non-null `temperature*`, `humidity*` and `precipitation*` limits into the plant's `environmentRequirements` and records that they came from the species.
- `GET /plants/{plantId}` and `GET /crops/{cropId}/plants` include `species: { id, commonName, scientificName } | null` when linked, so S15 can show the linked names after a cold start. `speciesId` remains available for PATCH requests and cache identity.
- Unlinking (`speciesId: null`): clears `environmentRequirements` only if they came from the species.
- Existing plants with a `speciesId` that is not in the catalog: set to `null` by a one-time migration (risk R-6; confirm there is no real data first).
- `GET /plants/{plantId}/care`: Bearer and read access. `200` -> `{ message, error: null, care: { temperatureMinC, temperatureMaxC, humidityMinPercent, humidityMaxPercent, wateringIntervalDays, sunlight, notes, source, sourceRef } }`, each nullable except `source`. Errors: `422 SPECIES_NOT_LINKED`, `404 PLANT_CARE_NOT_FOUND`, plus 401, 403, 404 for the plant.
- Alerts remain computed by the existing engine from the plant's `environmentRequirements`. Because of the data limits above, species-based alerts are temperature-only in this version.

## BD-09 Aggregated alerts

- `GET /alerts`: Bearer; query `range=day|week` or `days=1..16` (not both), default `range=week`; `page`, `limit`; optional `cropId`.
- Evaluates every crop the user can access and returns `{ message, error: null, source, generatedAt, days, alertCount, alerts: Alert[], pagination }`.
- `Alert` = existing `ClimateAlert` fields plus `cropId` and `cropName`. The `id` must be deterministic for the same plant, date, metric and condition (for example a stable hash), so the app can keep a local "seen" set across refreshes.
- Sort: `date` ascending, then plant name. Alerts are computed on demand; nothing is persisted and there is no server-side "seen".
- `GET /crops/{cropId}/alerts` stays as is.
- Mobile derives titles from `metric` and `condition`; there is no `advice` field in this version.

## BD-10 `weatherCode` in the forecast (optional)

- Add `weatherCode: integer | null` (WMO code) to each `Forecast.daily` item. Open-Meteo provides a daily weather code.
- Mobile hides the weather icon when the field is absent. Priority P2.

## BD-11 Device registration and scheduled alert push

Pending: Firebase project and service account (`OI-03`). The scope below is documented so it can be built when available.

- `POST /users/me/devices` with `{ token: string, platform: "android" }`: upsert by token; a token already registered to another user is reassigned to the caller (shared devices); `201` -> `{ message, error: null, device: { id } }`.
- `DELETE /users/me/devices/{deviceId}`: `204`. The app calls it on log out.
- Scheduled job: runs once a day. Time and time zone are configuration (suggested defaults `ALERT_PUSH_TIME=07:00`, `ALERT_PUSH_TZ=America/La_Paz`; confirm). For each user with `alerts = true` and at least one device, evaluate `range=week` alerts and send one push per new alert key.
- De-duplication table `alert_notifications(userId, alertKey, sentAt)`; do not resend the same key.
- Sending uses the Firebase Admin SDK or the FCM HTTP v1 API (the legacy API is shut down). Remove tokens that FCM reports as invalid.
- Payload (data message): `type = "alert"`, `alertId`, `cropId`, plus title and body text.
- Credentials come from environment variables, never from Git.
- Separate from `GET /alerts`: push notifies; the alerts list is pulled on demand.

## BD-12 Password recovery

Pending: email provider (`OI-04`).

- Only accounts whose `usernameEmail` is an email address can recover. Username-only accounts cannot; registration does not force an email.
- `POST /auth/forgot-password` `{ usernameEmail }`: always `202` with a generic message whether or not the account exists. If it is an email account, create a 6-digit single-use code, store only its hash, expire it after 15 minutes, allow at most 5 attempts, and send it by email.
- `POST /auth/reset-password` `{ usernameEmail, code, newPassword }`: validates code and password rules; `200` on success (no token returned); `400` for an invalid or expired code; `429 RATE_LIMITED` when abused. The new password must follow registration rules.
- Both endpoints are public and rate limited. Defaults (code length, expiry, attempts) are proposals.
