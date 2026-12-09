---
id: 018
name: release-validation
status: Draft
priority: P0
type: Cross-cutting verification (Mobile, with backend contract freeze)
depends_on: [all implemented specs]
backend_entries: [all, contract freeze]
---

# 018 - Release Validation and Delivery

## 1. Objective

Prove that the delivered app does what the specs say and what the course guide requires: build, tests, navigation, light and dark themes, rotation and recreation, offline behavior, persistence after restart, security and dependency hygiene. It also freezes the database schema and the API contract, completes traceability, and produces the delivery report with what is implemented and what is pending.

## 2. Scope

In: schema freeze, verification checklists, security and dependency audits, accessibility pass, demo preparation, traceability matrix, delivery report, consolidation of the original documents (if time allows).

Out: new features. Anything found missing is recorded as pending or fixed inside its owning spec, not here.

## 3. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-018-01 | **Schema freeze**: confirm every Room entity of every implemented spec, set the final version number, commit the exported schema JSON, and from this point require migrations for schema changes (`C-DATA-02`). `fallbackToDestructiveMigration` must not exist in the code. |
| FR-018-02 | **Contract freeze**: every backend register entry is `Implemented` or documented as deferred; the API guide and Swagger match the real behavior; the register and the UI change log are up to date. |
| FR-018-03 | **Build and tests**: `./gradlew clean assembleDebug testDebugUnitTest` and the instrumented tests pass; the release build assembles with `agroclima.apiBaseUrl` provided. |
| FR-018-04 | **Course guide checklist** (guide sections "Lista de requisitos" and "Gradle y calidad"): navigable screens with consistent UI; Fragments with Navigation; separation of UI, ViewModels and data; efficient list with images and empty, loading and error states; DataStore for preferences and Room for structured data; Retrofit with coroutines, DTO conversion and error handling; WorkManager for deferred reliable work; light and dark palettes with semantic resources; strings and dimensions in resources; basic accessibility; minimal dependencies and permissions; no secrets in the repository; behavior tests. Each item is mapped to the spec and evidence that proves it. |
| FR-018-05 | **Functional regression**: run the journey script of section 5 on a clean install against the real backend, in light and dark. |
| FR-018-06 | **Robustness**: rotation and process recreation on every screen with a form or state; airplane mode on every screen that shows cached data; persistence after killing and restarting the app (session, theme, preferences, drafts, cached lists, pending uploads). |
| FR-018-07 | **Security audit**: search the repository and history for secrets (tokens, keys, `google-services.json`, passwords); confirm `allowBackup=false`, only the declared permissions, no body logging, release without the logging interceptor, no cleartext in release, token only in ciphertext. |
| FR-018-08 | **Dependency audit**: no unused or duplicated dependency; no version literals outside the catalog; no deprecated library introduced by the project (for example `security-crypto`). |
| FR-018-09 | **Accessibility pass**: touch targets, content descriptions, contrast (spec 002 test), status never by color alone, text scaling to 130 percent without clipping on the main screens. |
| FR-018-10 | **Traceability**: `docs/architecture/traceability-matrix.md` lists every requirement group, its spec, screens, endpoints, tests and status; it is updated from the evidence of each spec. |
| FR-018-11 | **Delivery report** `docs/architecture/delivery-report.md`: implemented, pending, deferred (with reasons), known limitations (temperature-only alerts, no polygons, username-only accounts cannot recover, and others found), setup and run instructions, demo script, test data used. |
| FR-018-12 | **Consolidation (if time allows)**: merge the change registers into updated copies of the original API guide and UI Spec, keeping the originals' history. |
| FR-018-13 | **Demo preparation**: a backend dataset with a user, a crop at a cold location, plants linked to a temperature-limited species, one crop without photos and one with photos, and a documented route through the app. |

## 4. Verification checklists

### 4.1 Per-screen matrix (every screen S01-S22 that exists)

For each screen record: light OK, dark OK, rotation OK, offline OK (where applicable), empty state OK, error state OK, accessibility OK, strings in resources OK.

### 4.2 Persistence after restart

Session (stay logged in), theme mode, alerts preference (including dirty sync), crop drafts, cached crops, plants, forecast, alerts and care, pending photo uploads resume.

### 4.3 Journeys (section 5)

Executed against the real backend; results recorded with the date, device or emulator and API level.

## 5. Journey script

| # | Journey | Expected |
|---|---------|----------|
| J1 | Fresh install -> Welcome -> Sign up -> location -> create account -> Login | Account created snackbar, prefilled identifier, login succeeds, Home opens |
| J2 | Home empty -> Create first crop with a photo from the camera -> "Crop created" -> Add plant with species | Crop and plant exist, photo uploads in the background, species linked |
| J3 | Crop details -> Forecast tab (Day/Week, attribution) -> Advice tab | Forecast shown with attribution; alerts or the empty message |
| J4 | Alerts tab -> open an alert -> Go to crop | Seen state and badge update |
| J5 | Edit crop (clear description, change location) -> forecast refreshes | Values saved; cleared description persists |
| J6 | Profile -> edit name and clear city -> change password -> change location | Snackbars; forecast on Home reflects the new location |
| J7 | Settings -> theme Dark -> restart app | Theme persists |
| J8 | Airplane mode -> open Home, Crops, Alerts, Crop details | Cached data with `Updated {time}`, no blocking dialogs |
| J9 | Airplane mode -> toggle alerts preference -> reconnect | Local value kept, snackbar; worker syncs later |
| J10 | Create a crop draft -> back -> Drafts chip -> continue -> save | Draft flow works and the draft is removed after saving |
| J11 | Session expiry (token invalidated on the backend) -> any call | Welcome with "Session expired. Log in again." |
| J12 | Log out | Welcome, back stack empty, local data cleared except theme |
| J13 | (If implemented) Push and password recovery journeys | Per specs 016 and 017 |

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-018-01 | The Room schema is frozen with the final version, the JSON is committed and no destructive fallback exists. | Repository check |
| AC-018-02 | Every backend register entry is Implemented or recorded as deferred with its mobile impact; the API guide matches the real API. | Register and guide review |
| AC-018-03 | Clean build, unit tests and instrumented tests pass; the release build assembles. | Command output saved in the report |
| AC-018-04 | Every item of the course guide checklist has a named spec and evidence. | Table in the delivery report |
| AC-018-05 | Journeys J1 to J12 pass in light and dark, or each failure is logged with a decision (fix, defer, document). | Journey log |
| AC-018-06 | Every screen row of the per-screen matrix is filled and has no unexplained failure. | Matrix |
| AC-018-07 | Persistence after restart verified for every item of section 4.2. | Checklist |
| AC-018-08 | The security audit finds no secret in the repository or history and confirms every item of FR-018-07. | Audit notes |
| AC-018-09 | The dependency audit finds no unused, duplicated or deprecated dependency. | Audit notes |
| AC-018-10 | Accessibility checks pass on the main screens including 130 percent text scale. | Scanner output and screenshots |
| AC-018-11 | The traceability matrix has no requirement without a spec, no spec without evidence, and no acceptance criterion without a test or manual check. | Matrix review |
| AC-018-12 | The delivery report lists implemented, pending, deferred and known limitations and contains run instructions and the demo script. | Report review |
| AC-018-13 | The demo dataset exists and the demo route is rehearsed once end to end. | Rehearsal note |

## 7. Dependencies and references

Upstream: every implemented spec. References: course guide sections "Lista de requisitos para el proyecto individual", "Gradle y calidad", "Lo que no conviene copiar literalmente"; constitution `C-TEST-*`, `C-DATA-02`, `C-SEC-*`; decision log priorities and risks.
