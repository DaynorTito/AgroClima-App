---
id: 017
name: password-recovery
status: Blocked (email provider pending, OI-04)
priority: P2
type: Backend (new) + Mobile
depends_on: [003]
screens: [S06 Forgot Password, S07 Reset Password]
backend_entries: [BD-12]
feature_flag: FeatureFlags.PASSWORD_RECOVERY
open_items: [OI-04]
---

# 017 - Password Recovery

## 1. Objective

Let a user who forgot the password regain access with a one-time code sent by email. Recovery works only for accounts whose identifier is an email address; registration does not require an email (decision D-17), so username-only accounts cannot recover and must be told so up front.

## 2. Scope

In: S06, S07, backend endpoints, code generation and delivery, rate limiting, enabling the link on Login and the helper in registration through the feature flag.

Out: email verification at registration, changing the email, social login, refresh tokens.

Status: specified so it can be built when an email provider is chosen. Until then `FeatureFlags.PASSWORD_RECOVERY` stays false: the "Forgot password?" link on Login and the helper text in registration stay hidden.

## 3. Contracts (details in register BD-12)

| Call | Status | Notes |
|------|--------|-------|
| `POST auth/forgot-password` (public) | NEW | `{ usernameEmail }` -> always `202` with a generic message; for email accounts it sends a 6-digit code (valid 15 minutes, 5 attempts, only its hash stored); `429 RATE_LIMITED` when abused |
| `POST auth/reset-password` (public) | NEW | `{ usernameEmail, code, newPassword }` -> `200` without token; `400` invalid or expired code or weak password; `429` |

Code length 6, expiry 15 minutes and 5 attempts are proposals; the backend entry is authoritative once implemented.

## 4. Functional requirements

### Mobile

| ID | Requirement |
|----|-------------|
| FR-017-01 | **S06** toolbar back arrow, title "Forgot password". Explanation "Enter your email or username and we will send you a code.". Field "Email or username *" (non-empty). Helper "Password recovery is available only for accounts registered with an email.". Button "Send code" enabled when valid. |
| FR-017-02 | Send code calls `POST auth/forgot-password`. For every successful response (the same for existing and unknown accounts) show the snackbar "If the account exists, we sent a code." and open S07 passing the identifier. 429 -> snackbar "Too many requests. Try again later."; network and 5xx -> D-ERROR. |
| FR-017-03 | **S07** toolbar back arrow, title "Reset password". Fields: Code * (number keyboard, 6 digits), New password * (registration rules), Confirm new password * (client-only). Button "Reset password". Text button "Resend code" with a 60-second cooldown that calls `forgot-password` again (may be omitted if time is short). |
| FR-017-04 | Reset calls `POST auth/reset-password`. Success -> Login with the identifier prefilled and snackbar "Password updated". 400 with an invalid or expired code -> error under Code "The code is invalid or has expired"; weak password -> rules message under New password; 429 -> snackbar. |
| FR-017-05 | The flow never reveals whether an account exists and never stores the code or passwords outside memory. |
| FR-017-06 | Enabling: set `FeatureFlags.PASSWORD_RECOVERY = true`; this shows the Login link (003) and the registration helper (005). |

### Backend [BACKEND]

| ID | Requirement |
|----|-------------|
| FR-017-07 | Table for reset codes (user, code hash, expiry, attempts, usedAt); creating a new code invalidates previous ones for the user. |
| FR-017-08 | `forgot-password` always answers `202` with the same body and similar timing for existing, unknown and username-only accounts; sends email only for email accounts. |
| FR-017-09 | `reset-password` verifies the code with a constant-time comparison, enforces expiry and the attempt limit, applies the registration password rules, updates the password hash, marks the code used and invalidates other active codes. Existing JWTs are not invalidated unless the backend supports it (documented). |
| FR-017-10 | Both endpoints are public and rate limited (per identifier and per IP). |
| FR-017-11 | An email sender interface with an implementation for the chosen provider (`OI-04`) and a log-only implementation for development that never logs the code in production. |

## 5. Strings (English)

`forgot_title` "Forgot password"; `forgot_explanation` "Enter your email or username and we will send you a code."; `forgot_helper` "Password recovery is available only for accounts registered with an email."; `forgot_send_code` "Send code"; `forgot_sent` "If the account exists, we sent a code."; `reset_title` "Reset password"; `reset_code_label` "Code *"; `reset_new_password` "New password *"; `reset_confirm_password` "Confirm new password *"; `reset_submit` "Reset password"; `reset_resend` "Resend code"; `reset_code_error` "The code is invalid or has expired".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-017-01 | With the flag off, the Login link and the registration helper are hidden and S06 and S07 are unreachable. With the flag on they appear. | Unit plus manual |
| AC-017-02 | S06 enables Send code only for a non-empty identifier; the response handling is identical for existing and unknown accounts. | Unit |
| AC-017-03 | After Send code the snackbar text is exact and S07 opens with the identifier; 429 and network errors are handled. | Unit |
| AC-017-04 | S07 validates a 6-digit code, the password rules and the confirmation; Reset is disabled until valid. | Unit |
| AC-017-05 | Success opens Login with the identifier prefilled and the snackbar "Password updated". | Unit plus manual |
| AC-017-06 | Invalid or expired code shows the exact message under the code field; weak password shows the rules; 429 shows the snackbar. | Unit |
| AC-017-07 | Resend code has a 60-second cooldown (if implemented). | Unit |
| AC-017-08 | **[BACKEND]** Responses of `forgot-password` are identical for existing, unknown and username-only accounts; an email is sent only for email accounts. | Backend tests |
| AC-017-09 | **[BACKEND]** Codes are single use, expire, are limited to the attempt count, are stored hashed and compared in constant time; a new code invalidates earlier ones. | Backend tests |
| AC-017-10 | **[BACKEND]** Rate limiting applies per identifier and per IP and returns `429 RATE_LIMITED`. | Backend tests |
| AC-017-11 | End to end with the real provider: an email account receives a code, resets the password and logs in with the new one; the old password no longer works. | Manual demo |

## 7. Dependencies and references

Upstream: 003 (Login, prefill, flag), 005 (registration helper). Backend: BD-12.
References: UI Spec S06, S07; register BD-12; decision log D-17, OI-04; change log UC-20.
