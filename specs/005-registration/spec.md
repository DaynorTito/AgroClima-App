---
id: 005
name: registration
status: Implemented
priority: P0
type: Mobile only (EXISTING endpoint)
depends_on: [001]
prerequisite_tasks: [T-003-08, T-004-07]
screens: [S04 Register, S05 in REGISTER mode]
open_items: [OI-12]
---

# 005 - Registration

## 1. Objective

Let a new user create an account: collect personal data and credentials (S04), choose the account location (S05 in REGISTER mode) and create the account. An email is NOT mandatory (decision D-17): the identifier may be an email or a username.

## 2. Scope

In: S04, registration state holder, REGISTER mode handler for spec 004, `POST users`, error handling back to S04.

Out: login after registration (003 handles the redirect target), password recovery (017), email verification (not in the API).

## 3. Contract

| Call | Status | Request | Success | Errors |
|------|--------|---------|---------|--------|
| `POST users` (public) | EXISTING | `{ firstName, lastName, usernameEmail, password, alerts, locationLatitude, locationLongitude, city?, country? }` | `201 { user:{id,usernameEmail} }`, no token | 400 VALIDATION, 409 ALREADY_EXISTS, 5xx, network |

Field rules (API guide section 4): `firstName` and `lastName` 1-50; `usernameEmail` valid email or 3-30 alphanumeric characters, maximum 255 (backend lowercases it); `password` 8-128 characters with at least one uppercase letter, one lowercase letter, one digit and one symbol; `alerts` boolean default true; coordinates in range; `city` and `country` up to 100.

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-005-01 | **S04** has a toolbar with back arrow and title "Create account", a header (`person_add` icon 32dp and text "Join AgroClima"), the fields below, the `* Required` note and the text "Already have an account? Log in". |
| FR-005-02 | Fields: First name * (1-50), Last name * (1-50), Email or username * , Password * (visibility toggle, rules helper text below), Confirm password * (must equal Password; never sent), checkbox "Receive weather alerts" (checked by default, sent as `alerts`). Continue button enabled only when the whole form is valid. |
| FR-005-03 | Messages: "First name is required", "Last name is required", "Maximum 50 characters", "Enter a valid email or a username of 3 to 30 letters and numbers", "Use at least 8 characters with uppercase, lowercase, a number and a symbol", "Passwords do not match". Validation runs on focus loss and on submit. |
| FR-005-04 | Helper under the identifier field, shown only when `FeatureFlags.PASSWORD_RECOVERY` is true: "Use an email address if you want to be able to recover your password." |
| FR-005-05 | Continue validates locally and opens S05 in REGISTER mode. No API call here. |
| FR-005-06 | The form state lives in a ViewModel scoped to the registration navigation graph (S04 and S05). The password and confirmation are kept only in memory and are cleared on success, on leaving the graph, and are empty after process death. |
| FR-005-07 | REGISTER handler for S05: sends `POST users` with the form values, the chosen coordinates and `city` and `country` when known. |
| FR-005-08 | Success: go to Login with the identifier prefilled and the snackbar "Account created. Log in to continue.". The registration state is discarded. No token is stored. |
| FR-005-09 | 409: dialog "This email or username is already in use." (single Accept button), return to S04 with the error on the identifier field. |
| FR-005-10 | 400: return to S04 and show each `details[].field` issue under the matching field (`password`, `usernameEmail`, `firstName`, `lastName`); an issue without a matching field uses D-ERROR. Network or 5xx: D-ERROR and stay on S05 with the selection kept. |
| FR-005-11 | Password symbol rule on the client: at least one character that is neither a letter, a digit nor whitespace. The server is the authority; its 400 on `password` replaces the client message (`OI-12`: exact backend definition of "symbol"). |
| FR-005-12 | Double submission is prevented: the button is disabled while the request is in flight. |

## 5. Flow

S03 or S02 -> S04 -> (valid) -> S05 (REGISTER) -> confirm -> `POST users` -> success -> S03 (prefilled, snackbar). Back from S05 returns to S04 with data kept. Back from S04 leaves the graph and discards the state.

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-005-01 | Continue stays disabled until all required fields are valid and passwords match; each message appears under its field on focus loss. | Unit |
| AC-005-02 | Identifier accepts `farmer@example.com` and `farmer01`; rejects 2-character names, names with symbols, and strings over 255 characters. | Unit |
| AC-005-03 | Password validator accepts `Abcdef1!` and rejects 7 characters, missing uppercase, missing lowercase, missing digit, missing symbol and more than 128 characters. | Unit |
| AC-005-04 | The checkbox is checked by default and its value is sent as `alerts`. | Unit |
| AC-005-05 | Continue opens S05 in REGISTER mode with the title "Your location" and the button "Create account"; no network call happens before confirm. | Unit plus manual |
| AC-005-06 | The request body contains exactly the fields of the contract, with `city` and `country` omitted when unknown, and never the confirmation password. | Unit (MockWebServer) |
| AC-005-07 | Success navigates to Login with the identifier prefilled and the snackbar once; the registration state is cleared. | Unit plus manual |
| AC-005-08 | 409 shows the dialog text exactly and marks the identifier field after returning to S04. | Unit plus manual |
| AC-005-09 | 400 with `details` for `password` and `usernameEmail` marks both fields on S04. | Unit |
| AC-005-10 | Network and 5xx errors show D-ERROR and keep the user on S05 with the selection. | Unit |
| AC-005-11 | Passwords are absent from saved state and logs; they are empty after process death. | Review plus unit |
| AC-005-12 | The recovery helper text appears only when the flag is on. | Unit |
| AC-005-13 | Back from S05 keeps S04 data; Back from S04 discards it. | Manual |

## 7. Dependencies and references

Upstream: implemented Login task T-003-08 (destination and prefill), S05 task T-004-07 (screen and handler interface), and T-002-03 design tokens. Per D-42, spec close-out checks do not gate implementation. Downstream: none.
References: UI Spec S04, S05 (REGISTER), section 8; API guide section 4 (`POST /users`); constitution `C-SEC-02`, `C-UI-09`; decision log D-17; change log UC-20.
