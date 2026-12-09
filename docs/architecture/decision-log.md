# Decision Log, Open Items and Roadmap

Last updated: 2026-12-09. A proposal is not a decision until it is marked Approved (constitution section 13).

## 1. Decisions

Source: `Owner` = stated by the project owner; `Delegated` = chosen by the analyst because the owner delegated it, accepted by the owner when asking to proceed.

| ID | Decision | Source | Status | Specs |
|----|----------|--------|--------|-------|
| D-01 | All artifacts, docs, identifiers and app text in English | Owner | Approved | all |
| D-02 | Build values: `com.example.agroclima`, compileSdk 37, minSdk 29, targetSdk 36, versionCode 1, versionName 1.0 | Owner | Approved | 001 |
| D-03 | Work on the existing Android project (brownfield) | Owner | Approved | 001 |
| D-04 | Backend changes are part of the project when the app needs them | Owner | Approved | register |
| D-05 | One geographic point per crop; polygons out of scope for this version | Owner | Approved | 004, 007 |
| D-06 | Account deletion out of scope | Owner | Approved | 015 |
| D-07 | Crop sharing out of scope; documented as future; role is displayed | Owner | Approved | 007, 008 |
| D-08 | Fields can be cleared with `null` (backend change) | Owner | Approved | BD-01 |
| D-09 | Alert preferences have one source of truth; partial PATCH | Owner | Approved | BD-02 |
| D-10 | Distinct error codes for expired session and wrong credentials | Owner | Approved | BD-03 |
| D-11 | Crops and plants have photo arrays; camera; default placeholder; WorkManager upload | Owner | Approved | 006 |
| D-12 | Alerts cached in Room for offline use | Owner | Approved | 012 |
| D-13 | WorkManager for preference sync and photo upload retries | Owner | Approved | 006, 014 |
| D-14 | Manual dependency injection | Owner | Approved | 001 |
| D-15 | Species requirements, care and advice come from external sources or own DB; no invented agronomic data; unverified values are `null` | Owner | Approved | 009 |
| D-16 | Initial species set: potato, quinoa, maize, barley, faba bean, oca, wheat, onion, tomato, carrot | Owner | Approved | 009 |
| D-17 | Password recovery in scope; only for accounts with an email; email not forced at registration | Owner | Approved | 017 |
| D-18 | Push notifications in scope (documented); Firebase configuration pending | Owner | Approved | 016 |
| D-19 | Push job runs once daily in the morning; time configurable | Owner | Approved | BD-11 |
| D-20 | Hide the three alert settings without real behavior (min urgency, worsens, improves) | Owner | Approved | 014 |
| D-21 | Change registers first; consolidate original documents at the end | Owner | Approved | docs |
| D-22 | Folder structure only; no Spec Kit commands | Owner | Approved | all |
| D-23 | Lab SharedPreferences activity discarded | Owner | Approved | - |
| D-24 | `POST /crops/{id}/plants` returns `plants[]` of created items in request order | Delegated | Approved | BD-04 |
| D-25 | Alerts: `range=week`, new aggregated `GET /alerts`, deterministic ids, seen state local | Delegated | Approved | BD-09, 012 |
| D-26 | Token storage: Keystore AES-GCM key plus DataStore ciphertext | Delegated | Approved | 001 |
| D-27 | Maps: MapLibre Native with OpenFreeMap (osmdroid repository archived; Google Maps needs billing and a key) | Delegated | Approved | 004 |
| D-28 | kotlinx.serialization for JSON | Delegated | Approved | 001 |
| D-29 | Species catalog is an own table seeded from FAO ECOCROP (CC BY 4.0) plus curated aliases; no runtime external API; limits copied to the plant when a species is linked; alerts temperature-only in v1 | Delegated | Approved | BD-07, BD-08 |
| D-30 | No AI feature in this version; AI recommendations are future | Delegated | Approved | - |
| D-31 | Geocoding through Android `Geocoder`; no refresh token | Delegated | Approved | 004, 003 |
| D-32 | Primary button contrast kept at the UI Spec value until the owner decides | Delegated | Open (OD-002-1) | 002 |
| D-33 | Crop drafts keep text and location only (no photos) in v1 | Delegated | Approved | 007 |
| D-34 | Home main temperature is today's `tempMax` with `tempMin` as the low caption | Owner | Approved | 013 |
| D-35 | The Room database is created by spec 003 (first entity: cached user profile); schema may change without migrations until the freeze in spec 018, except where an owner-approved migration is required to preserve existing local data | Delegated | Approved, amended by D-43 | 003, 018 |
| D-36 | Feature flags `PASSWORD_RECOVERY` and `PUSH` (default false) gate specs 017 and 016 so the app is complete without them | Delegated | Approved | 003, 016, 017 |
| D-37 | Marker dragging on the map picker is optional; tap-to-move is required | Delegated | Approved | 004 |
| D-38 | Alerts are shown soonest date first (the UI Spec said newest first, which does not fit forecast alerts) | Delegated | Approved | 012 |
| D-39 | A device push token is reassigned to the user who registers it (protects shared devices) | Delegated | Approved | 016 |
| D-40 | Crop role is shown always in crop details and in the list only for Member | Delegated | Approved | 007, 008 |
| D-41 | Outfit font files are bundled from Google Fonts under SIL OFL 1.1; license is retained in `AgroClima/THIRD_PARTY_LICENSES/Outfit-OFL.txt` | Spec 002 | Approved | 002 |
| D-42 | Feature-first sequencing: spec 003 may start after T-002-01 through T-002-03; spec 004 may start after T-003-08, T-003-09 and the same design-system foundation; spec 005 may start after T-003-08 and T-004-07. Remaining shared design-system tasks and spec close-out checks do not gate feature implementation. | Owner | Approved | 002, 003, 004, 005 |
| D-43 | Extend the existing AgroClima Room v1 database to v2 with `UserEntity` and a non-destructive migration that preserves crop and plant data | Owner | Approved | 003 |

## 2. Open items

| ID | Item | Blocks | Rule meanwhile |
|----|------|--------|----------------|
| OI-01 | Backend stack, database, ORM (repository not inspected) | backend plans | Do not assume; run BD-00 |
| OI-02 | JWT lifetime | UX of long sessions | Do not assume; BD-00 |
| OI-03 | Firebase project and service account | 016 | Document only |
| OI-04 | Email provider for recovery codes | 017 | Document only |
| OI-05 | Production API base URL | release build | Release build fails if not provided |
| OI-07 | MapLibre version and its `minSdk` against 29 | 004 | Resolved: `org.maplibre.gl:android-sdk:13.8.0` is a stable Maven Central release; its Android manifest declares no higher `minSdk`; verify merged manifest/build in T-004-01 |
| OI-08 | Dark map style availability | 004 | Resolved: OpenFreeMap's documented Liberty style is used in both app themes; no dark style is specified |
| OI-09 | Contents of the existing Android project | 001 | Task T-001-01 |
| OI-10 | Verification of species values against ECOCROP, temperature mapping rule | 009 | Unverified values stay `null` |
| OI-11 | Default push time and time zone | 016 | Suggested 07:00 America/La_Paz, confirm |
| OD-002-1 | Button contrast 4.20:1 | 002 | Keep UI Spec value |
| OI-12 | Exact backend definition of "symbol" in the password rule | 005 client validation | Client rule: any character that is not a letter, digit or whitespace; server response wins |

## 3. Priorities (five-day window)

| Tier | Specs | Why |
|------|-------|-----|
| P0 | 001, 002, 003, 004, 005, 007, 008, 010 (without species), 011 (forecast), 014 (theme and DataStore part), 018 | Covers the course guide's evaluated topics: Fragments and Navigation, MVVM, lists with images and states, DataStore, Room, Retrofit with coroutines, light and dark theme, tests and validation |
| P1 | 006 (camera photos and WorkManager), 009 (species minimum), 012, 013, 015 | Core AgroClima value and the WorkManager requirement |
| P2 | 016, 017 | First to cut |
| Simplify | Crop drafts without photos; alert filters limited to All and Unseen; alert settings limited to the master switch | Saves time without losing a requirement |

Backend work (register entries) follows the tier of the spec that needs it.

## 4. Spec map and dependencies

| Spec | Screens or scope | Depends on |
|------|------------------|------------|
| 001 app-foundation | shell, networking, session, conventions | constitution |
| 002 design-system | theme, components, mappers | 001 |
| 003 login-session | S01, S02, S03 | 001, 002 |
| 004 location-picker | S05 (all modes' shared UI), map wrapper | 001, 002 |
| 005 registration | S04, S05 register mode | 003, 004 |
| 006 media-photos | camera, picker, compression, upload queue, placeholder | 001, 002, 003 |
| 007 crop-management | S09, S10, S11, delete, drafts | 003, 004 (006 for photos) |
| 008 crop-details | S12 shell | 007 |
| 009 species-catalog | S16, care section, backend catalog | 008 |
| 010 plant-management | S13, S14, S15 | 008 (009 for species) |
| 011 weather-forecast | weather block, Forecast tab | 008 |
| 012 alerts | S17, S18, Advice tab, badge | 008, 010 (009 for data) |
| 013 home-dashboard | S08 | 007, 011, 012 |
| 014 app-settings | S22, DataStore, theme mode | 002, 003 |
| 015 user-profile | S19, S20, S21, S05 profile mode | 004, 014 |
| 016 push-notifications | permission, token sync, deep link | 012, 014 |
| 017 password-recovery | S06, S07 | 003 |
| 018 release-validation | cross-cutting verification, schema freeze | all |

Critical data chain: species catalog -> link species to plant -> requirements copied -> alerts (existing engine plus forecast) -> push. With an empty catalog no alert appears.

## 5. Five-day schedule (proposal)

| Day | Mobile | Backend |
|-----|--------|---------|
| 1 | Constitution approval, 001, 002, 003 | BD-00, BD-03 |
| 2 | 004, 005, 007, 008 | BD-01, BD-04, BD-05 |
| 3 | 011, 010 | BD-07, BD-08 (minimum catalog), BD-10 optional |
| 4 | 006, 012, 013, 014, 015 | BD-06, BD-09, BD-02 |
| 5 | 018 verification and fixes | freeze the contract |

Checkpoint in the middle of day 3: if P0 is not stable, drop 016 and 017 and trim P1. Demo risk: alerts need a forecast that crosses a limit; prepare a crop at a cold location for the demonstration.

## 6. Risks (carried from the analysis)

R-1 username-only accounts cannot recover by email; R-2 JWT lifetime unknown; R-3 `Photo` schema not defined in the API guide; R-4 camera images exceed 5 MiB (compress on device); R-5 `google-services.json` and service credentials stay out of Git; R-6 validating `speciesId` against the catalog affects existing plants; R-7 original UI Spec needs consolidation; R-8 ECOCROP limits are seasonal, so alerts are temperature-only; R-9 permission and picker behavior differ by Android version (minSdk 29, targetSdk 36).
