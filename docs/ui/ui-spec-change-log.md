# UI Spec Change Log

Purpose: differences between the original `AgroClima Mobile UI Specification` (v1.0, 2026-12-05) and the target state approved by the owner. Approved entries override the original document until it is consolidated at the end of the project. Specs cite entries as `UC-xx`. The original document is never edited.

Status tags in the original (`[DOC]`, `[BACKEND-GAP]`, `[PROPOSED]`, `[PENDING]`, `[LOCAL]`) are replaced by the constitution vocabulary: `EXISTING`, `MODIFY`, `NEW`, `LOCAL`, `PENDING`, `FUTURE`, `OUT`.

| ID | Area | Original | Target state | Backend | Specs |
|----|------|----------|--------------|---------|-------|
| UC-01 | Delete account (S19) | Row 13, dialog D-DELETE-ACCOUNT with a password step | Removed. `DELETE /users/me` exists but is not used. No re-authentication flow | none | 015 |
| UC-02 | Alerts data (S08, S12, S17, S18) | Client aggregates `GET /crops/{id}/alerts`; fields `name`, `advice`, `urgency`, `seen`, `createdAt` | Uses `GET /alerts` with `range=week`. Title is derived from `metric` and `condition`; description from `message`; `createdAt` from `generatedAt`. "Recommended action" section of S18 is hidden because there is no `advice` field. Alert severity today is only `warning` | BD-09 | 012, 013 |
| UC-03 | Seen state (S17, S18, badge) | `PATCH /alerts/{id}/seen` or local fallback | Local only: `SeenAlertEntity` in Room, keyed by the deterministic alert id. Per device | none | 012 |
| UC-04 | Alerts cache | Not listed | Room `AlertCacheEntity` so alerts show offline with `Updated {time}` | none | 012, 013 |
| UC-05 | Photos (S10, S11, S12, S13, S14, S15) | Crop photos `[PENDING]`; Photo Picker only | Crops and plants both have a photo array. Photos come from the device camera or the gallery (Photo Picker). Pending crop photos appear in the S12 hero until upload completes; placeholders show only when no uploaded or pending photo exists. Upload runs through a WorkManager queue with retries | BD-05, BD-06 | 006, 007, 008, 010 |
| UC-06 | Photo limits | Plants 5 per request, 20 per plant | Same limits for crops. Client compresses and resizes camera images to fit 5 MiB. HTTP 413 is not retried | BD-06 | 006 |
| UC-07 | Species and care (S15, S16) | Tagged `[DOC]` | Tagged `NEW`: not in the API guide. Backend builds the catalog, search and care endpoints | BD-07, BD-08 | 009, 010 |
| UC-08 | Plant requirements | Not captured in S13/S14 (alerts would stay empty) | Not entered by the user. Copied from the species when a species is linked. Alerts are temperature-only in this version | BD-08 | 009, 012 |
| UC-09 | Map provider | Open decision (Google Maps or osmdroid); "lite mode" preview; dark map style | MapLibre Native with an OpenFreeMap style, no API key. Read-only preview is the same view with gestures disabled. Dark map style only if available, otherwise light map in dark mode (to verify) | none | 004 |
| UC-10 | Location search (S05) | `GET /locations/search` `[PROPOSED]` with Geocoder fallback | Android `Geocoder` only. Backend search is `OUT` | none | 004 |
| UC-11 | Session | `POST /auth/refresh` `[PROPOSED]`; 401 handling by status | No refresh token. On `SESSION_EXPIRED` or `UNAUTHORIZED` (authenticated call) the user returns to Welcome with "Session expired. Log in again." `INVALID_CREDENTIALS` never logs out | BD-03 | 001, 003 |
| UC-12 | Language | English strings, structure ready for Spanish | English only for strings, docs, identifiers | none | all |
| UC-13 | SharedPreferences (section 7.1) | `launch_count`, `first_run_done` | Removed (lab requirement does not apply) | none | - |
| UC-14 | Token storage (section 7.3) | "Encrypted storage backed by Keystore" | Keystore AES-GCM key; ciphertext in DataStore. `security-crypto` not used (deprecated) | none | 001 |
| UC-15 | Add plant (S13) | Find new plant id by comparing the crop's plants before and after | Use `plants[]` from the response, in request order | BD-04 | 010 |
| UC-16 | Clearing text (S11, S20, S14) | Clearing a field cannot be persisted (backend ignores `null`) | Send `null` to clear `description`, `city`, `country` | BD-01 | 007, 010, 013 |
| UC-17 | Alert preferences (S19, S22) | Four fields read, then full `PUT`; `alerts` also editable in profile | Single source: preferences endpoints, partial `PATCH`. S20 does not send `alerts`. S22 shows only the master switch "Receive weather alerts"; minimum urgency, "forecast worsens" and "forecast improves" are hidden (no real behavior) but stay in the contract | BD-02 | 013, 014 |
| UC-18 | Role display (S09, S12) | Owner and member labels not shown | Show the role (owner or member) where relevant. Member sees no Edit or Delete crop actions. Sharing itself is `FUTURE` | BD-05 | 007, 008 |
| UC-19 | Push notifications (S03, S19, S22, S18) | Device registration `[PROPOSED]`, skip if not implemented | In scope (P2, Firebase pending). Permission requested when the user enables "Receive weather alerts" (and Android 13+). Token registered after login and on token refresh through WorkManager, removed on log out. Tapping a notification opens S18 (or S12). Distinct from the alert list | BD-11 | 016 |
| UC-20 | Password recovery (S06, S07) | `[PENDING]`; assumes any account | In scope (P2). Available only for accounts that have an email. S06 shows a helper explaining this. Registration does not force an email. Code-by-email flow | BD-12 | 017 |
| UC-21 | Crop recommendations (S12 Advice) | `GET /crops/{id}/recommendations` `[PROPOSED]` | `FUTURE`. The tab shows alerts only | none | 008, 012 |
| UC-22 | Room entities (section 7.4) | `CropDraftEntity`, `CropEntity`, `PlantEntity`, `ForecastCacheEntity`, `PlantCareEntity`, `SeenAlertEntity` | Add `AlertCacheEntity` and `PendingUploadEntity` (photo queue). Final fields are defined by the owner specs | none | 006, 012 |
| UC-23 | Contrast of status colors | Semantic colors used with text | In light mode healthy, monitoring and warning are below 4.5:1 on surfaces: use them for icons, strokes and indicators only; label text uses `on_surface`. Brand button contrast is 4.20:1: open decision OD-002-1 | none | 002 |
| UC-24 | Weather code icons | `[PROPOSED]` `weatherCode` | Optional (P2); hidden when absent | BD-10 | 011 |
| UC-25 | Open items 1 to 13 of the original | Open | See the decision log; items 1, 3, 4, 5, 6, 8, 9, 10, 11, 12 are resolved or re-scoped there | - | - |
| UC-26 | Cached profile (sections 7.4, S01, S08) | Room entities did not include the user | `UserEntity` caches the signed-in profile so Splash and Home work offline; created with the database in spec 003 | none | 003 |
| UC-27 | Map picker drag (S05) | Tap or drag moves the marker | Tap is required; dragging the marker is optional | none | 004 |
| UC-28 | Alert order (S17) | Newest first | Soonest alert date first (all alerts share the same creation time) | BD-09 | 012 |
| UC-29 | Crop drafts (S09, S10) | Drafts store photos copied to private storage | Drafts keep name, description and location only | none | 007 |
| UC-30 | Weather metric labels (S08, S12) | Weather values are shown with metric icons | Keep the icons and add visible Temperature (separate Min/Max values), Precipitation (amount and chance), Humidity, High and Low labels so each numeric value is understandable without relying on icons alone | none | 011, 013 |
| UC-31 | Plant species selection (S13, S14) | Plant species search is presented as needed for care info and alerts | Make explicit that species linking is optional; plants can be created without a species, while linked species provide care information and alert limits | BD-08 | 009, 010 |
| UC-32 | Current-location failure (S10) | Generic unavailable-location message | Tell the user to enable device Location or choose a point on the map | none | 007 |
| UC-33 | Plant list thumbnail (S12 Plants tab) | Green `eco` icon for every row | Show the earliest uploaded plant photo, with the `eco` placeholder only when no photo exists | BD-13 | 010 |
