---
id: 015
name: user-profile
status: Draft
priority: P1
type: Mobile (EXISTING endpoints; BD-01 for clearing city and country)
depends_on: [004, 014]
screens: [S19 Profile, S20 Edit Profile, S21 Change Password, S05 in PROFILE_CHANGE mode]
backend_entries: [BD-01]
---

# 015 - User Profile

## 1. Objective

Show and manage the signed-in user's account: view profile data and location, edit name, city and country, change location, change password, open settings and log out. Account deletion is out of scope (decision D-06).

## 2. Scope

In: S19, S20, S21, PROFILE_CHANGE handler for spec 004, logout entry point (uses `AuthRepository.logout()` from 003).

Out: delete account (`OUT`), email or username change (not editable), settings screen internals (014), password recovery (017).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET users/me` | EXISTING | via `UserRepository` (003) |
| `PATCH users/me` | EXISTING + MODIFY (BD-01, BD-02) | `firstName?`, `lastName?`, `city?`, `country?` (`null` clears); must not send `alerts`, `usernameEmail`, `password`, location |
| `PUT users/me/password` | EXISTING | `{ currentPassword, newPassword }` -> `200`; 401 `INVALID_CREDENTIALS`; 401 session; 422 `BUSINESS_RULE_VIOLATION` (same as current); 400 |
| `PUT users/me/location` | EXISTING | `{ locationLatitude, locationLongitude, city?, country? }` -> `200 { user }` |
| Alert preferences | via 014 | `AlertPreferencesRepository` |

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-015-01 | **S19** (root tab, title "Profile"): 72dp avatar with the initials of first and last name on `primary_container`; name (Headline); identifier (`usernameEmail`); location with `location_on` and `{city}, {country}` (coordinates with 2 decimals if both missing); read-only map preview 180dp; switch row "Receive weather alerts" (same repository as S22); list rows Edit profile (`edit`), Change location (`location_on`), Change password (`lock`), Settings (`settings`), Log out (`logout`). There is no Delete account control. |
| FR-015-02 | S19 shows cached profile data immediately and refreshes `GET users/me` on entry and on pull to refresh. |
| FR-015-03 | The alerts switch behaves exactly as in 014 (local write, dirty flag, PATCH, worker). |
| FR-015-04 | **S20 Edit profile**: fields First name * (1-50), Last name * (1-50), City (max 100), Country (max 100), read-only identifier line; Save enabled when the form is valid and changed. |
| FR-015-05 | S20 save: `PATCH users/me` with only changed fields; a cleared City or Country is sent as explicit `null` (BD-01). Success: update the cached profile, back to S19 with snackbar "Profile updated". 400: errors on fields. |
| FR-015-06 | **S21 Change password**: Current password *, New password *, Confirm new password * (equal to the new one, client-only); new password rules as in registration. Button "Update password". |
| FR-015-07 | S21 errors by `error.code`: 401 `INVALID_CREDENTIALS` -> "Current password is incorrect" under the current field (the user stays signed in); 401 `SESSION_EXPIRED`/`UNAUTHORIZED` -> shell session flow; 422 -> "The new password must be different from the current one" under the new field; 400 -> rules message under the new field. Success: back to S19 with snackbar "Password updated"; no new token is stored. |
| FR-015-08 | **Change location**: opens S05 in PROFILE_CHANGE mode (title "Change location", button "Save location") starting at the current point. The PROFILE_CHANGE handler sends `PUT users/me/location`; on success it updates the cached profile, invalidates the user forecast cache (011), returns to S19 and shows "Location updated". 400 -> D-ERROR; session errors -> shell. |
| FR-015-09 | **Log out**: dialog "Log out?" / "You will need to log in again to use AgroClima." with Cancel and Log out; confirm calls `AuthRepository.logout()` and navigates to Welcome with the back stack cleared. |
| FR-015-10 | Passwords are never stored, logged or kept in saved state. Forms survive rotation. |
| FR-015-11 | **[BACKEND]** BD-01 for `city` and `country`. |

## 5. Strings (English)

`profile_title` "Profile"; `profile_edit` "Edit profile"; `profile_change_location` "Change location"; `profile_change_password` "Change password"; `profile_settings` "Settings"; `profile_logout` "Log out"; `profile_logout_title` "Log out?"; `profile_logout_body` "You will need to log in again to use AgroClima."; `profile_updated` "Profile updated"; `profile_first_name` "First name *"; `profile_last_name` "Last name *"; `profile_city` "City"; `profile_country` "Country"; `password_current` "Current password *"; `password_new` "New password *"; `password_confirm_new` "Confirm new password *"; `password_update` "Update password"; `password_updated` "Password updated"; `password_error_current` "Current password is incorrect"; `password_error_same` "The new password must be different from the current one"; `location_updated` "Location updated".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-015-01 | S19 shows avatar initials, name, identifier, location, map preview, alerts switch and the five rows, and no delete-account control. | Unit plus manual |
| AC-015-02 | Offline S19 renders from cache; refresh failure shows the snackbar. | Manual |
| AC-015-03 | The alerts switch on S19 and S22 always show the same value. | Unit |
| AC-015-04 | S20 enables Save only when valid and changed; names reject 0 and 51 characters; city and country reject 101 characters. | Unit |
| AC-015-05 | S20 sends only changed fields; clearing City sends `"city": null`; it never sends `alerts`, identifier, password or location. | Unit (MockWebServer) |
| AC-015-06 | S21 validates the new password with registration rules and a matching confirmation; Update is disabled until valid. | Unit |
| AC-015-07 | 401 `INVALID_CREDENTIALS` marks the current-password field and does NOT log the user out; 401 `SESSION_EXPIRED` triggers the session flow; 422 and 400 map as in FR-015-07. | Unit |
| AC-015-08 | Successful password change returns to S19 with "Password updated" and keeps the same token. | Unit |
| AC-015-09 | Change location sends `PUT users/me/location`, updates the cached profile, invalidates the user forecast cache and shows "Location updated"; errors map as specified. | Unit plus manual |
| AC-015-10 | Log out requires confirmation, clears session and local data (spec 003 contract) and lands on Welcome with an empty back stack. | Instrumented plus manual |
| AC-015-11 | Passwords are absent from saved state and logs. | Review plus unit |
| AC-015-12 | **[BACKEND]** BD-01: `null` clears `city` and `country`; omitted leaves them unchanged. | Backend tests |
| AC-015-13 | All four screens render in light and dark without hardcoded colors. | Manual |

## 7. Dependencies and references

Upstream: 003 (profile, logout), 004 (picker), 014 (preferences repository), 011 (invalidation). Downstream: none.
References: UI Spec S19-S21, S05 PROFILE_CHANGE, 4.7; API guide section 4; register BD-01; decision log D-06, D-08, D-10; change log UC-01, UC-16, UC-17.
