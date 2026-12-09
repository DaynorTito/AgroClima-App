# Traceability Matrix (seed)

Created with the specs; completed by spec 018 (T-018-12) from the evidence in each spec's `tasks.md`. Status values: Planned, Draft, Implemented, Verified, Deferred.

## 1. Screens, specs and API operations

| Screen | Name | Spec | Operations used | Status tags |
|--------|------|------|-----------------|-------------|
| S01 | Splash | 003 | `GET users/me` | EXISTING |
| S02 | Welcome | 003 | none | LOCAL |
| S03 | Login | 003 | `POST auth/login` | EXISTING |
| S04 | Register | 005 | none (data held locally) | LOCAL |
| S05 | Your Location | 004 (+005, 007, 015 handlers) | `POST users` (005), `PUT users/me/location` (015), none for crops | EXISTING |
| S06 | Forgot Password | 017 | `POST auth/forgot-password` | NEW (BD-12) |
| S07 | Reset Password | 017 | `POST auth/reset-password` | NEW (BD-12) |
| S08 | Home | 013 | `GET users/me`, `GET users/me/forecast`, `GET alerts`, `GET crops?limit=3` | EXISTING, NEW (BD-09) |
| S09 | My Crops | 007 | `GET crops` | EXISTING, MODIFY (BD-05) |
| S10 | New Crop | 007 (006 photos) | `POST crops`, photo upload | EXISTING, NEW (BD-06) |
| S11 | Edit Crop | 007 (006 photos) | `GET`/`PATCH crops/{id}`, `PUT crops/{id}/location`, photo upload and delete | EXISTING, MODIFY (BD-01), NEW (BD-06) |
| S12 | Crop Details | 008 (tabs 010, 011, 012) | `GET crops/{id}`, `DELETE crops/{id}?deletePlants=true` | EXISTING, MODIFY (BD-05) |
| S12 Plants tab | Plants list | 010 | `GET crops/{id}/plants` | EXISTING |
| S12 Forecast tab | Forecast | 011 | `GET crops/{id}/forecast?range=week` | EXISTING |
| S12 Advice tab | Alerts of the crop | 012 | `GET alerts` (cached, filtered by crop) | NEW (BD-09) |
| S13 | Add Plant | 010 (006, 009) | `POST crops/{id}/plants`, photo upload | EXISTING, MODIFY (BD-04) |
| S14 | Edit Plant | 010 (006, 009) | `GET`/`PATCH plants/{id}`, photo upload and delete | EXISTING, MODIFY (BD-01) |
| S15 | Plant Details | 010 (009 care) | `GET plants/{id}`, `GET plants/{id}/care`, `PATCH plants/{id}`, `DELETE plants/{id}` | EXISTING, NEW (BD-08) |
| S16 | Species Search | 009 | `GET species/search` | NEW (BD-07) |
| S17 | Alerts | 012 | `GET alerts` | NEW (BD-09) |
| S18 | Alert Detail | 012 | cached alert (`GET alerts` refresh on miss) | NEW (BD-09) |
| S19 | Profile | 015 | `GET users/me`, preferences via 014 | EXISTING |
| S20 | Edit Profile | 015 | `PATCH users/me` | MODIFY (BD-01) |
| S21 | Change Password | 015 | `PUT users/me/password` | EXISTING |
| S22 | Settings | 014 | `GET`/`PATCH users/me/alert-preferences` | NEW (BD-02) |

## 2. Requirement groups to specs

| Requirement group | Source | Spec |
|-------------------|--------|------|
| Build configuration, dependencies, architecture, DI | Course guide 3, 4, 8; UI Spec 0.2 | 001 |
| Session, token security, error handling | UI Spec 7.3, 9; API guide 2, 4, 9 | 001, 003 |
| Theme, light and dark, tokens, accessibility | UI Spec 2; course guide 7 | 002 |
| Location selection and maps | UI Spec S05, 2.4; decision D-05, D-27 | 004 |
| Registration | UI Spec S04; API guide 4 | 005 |
| Photos (camera, upload queue, placeholders) | Decision D-11; WorkManager D-13 | 006 |
| Crop lifecycle, drafts, cache | UI Spec S09-S11; API guide 5 | 007, 008 |
| Plant lifecycle | UI Spec S13-S15; API guide 6 | 010 |
| Species, care, requirement auto-fill | Decision D-15, D-16, D-29 | 009 |
| Forecast and attribution | UI Spec 4.8; API guide 7 | 011 |
| Alerts, badge, offline cache | UI Spec S17, S18; decision D-12, D-25 | 012 |
| Home dashboard | UI Spec S08 | 013 |
| Preferences, theme mode, sync retries | UI Spec S22; decision D-09, D-13, D-20 | 014 |
| Profile and account | UI Spec S19-S21 | 015 |
| Push notifications | Decision D-18, D-19 | 016 |
| Password recovery | Decision D-17 | 017 |
| Validation and delivery | Course guide "Lista de requisitos", "Gradle y calidad" | 018 |

## 3. Backend entries to specs

| Entry | Spec(s) | | Entry | Spec(s) |
|-------|---------|-|-------|---------|
| BD-00 | all backend work | | BD-07 | 009 |
| BD-01 | 007, 010, 015 | | BD-08 | 009, 010 |
| BD-02 | 014 | | BD-09 | 012, 016 |
| BD-03 | 001, 003 | | BD-10 | 011 |
| BD-04 | 010 | | BD-11 | 016 |
| BD-05 | 007, 008 | | BD-12 | 017 |
| BD-06 | 006 | | | |

## 4. Course guide evaluation items to specs

| Guide item (requirements list) | Where it is covered |
|--------------------------------|---------------------|
| 1 Kotlin app, navigable screens, Fragments and Navigation | 001, 003-015 |
| 2 UI, ViewModels and data separated; Repository | 001 (rules), every feature spec |
| 3 Efficient list with images and states | 007, 010, 012 |
| 4 DataStore and Room | 014 (DataStore), 003, 007, 012 (Room) |
| 5 Retrofit with coroutines, DTOs, errors, cache strategy, WorkManager | 001, every feature spec, 006 and 014 (WorkManager) |
| 6 Light and dark palette, resources, accessibility | 002 |
| 7 Dependencies, permissions, secrets, tests | 001, 018 |
| 8 Validation (build, tests, navigation, theme, persistence, rotation, offline) | 018 |

## 5. Evidence status

To be filled by spec 018: one row per acceptance criterion with its evidence reference.
