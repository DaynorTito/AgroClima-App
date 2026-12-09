---
id: 009
name: species-catalog
status: Draft
priority: P1
type: Backend (new) + Mobile
depends_on: [001, 002, 003]
screens: [S16 Species Search, care section component used by S15]
backend_entries: [BD-07, BD-08]
open_items: [OI-10]
---

# 009 - Species Catalog, Care Information and Requirement Auto-fill

## 1. Objective

Let a user link a plant to a species, see its care information, and let alerts work without the user typing environmental limits: when a species is linked, the backend copies the species' verified limits into the plant. Data comes from an own catalog seeded from FAO ECOCROP and curated by the team; nothing is invented.

## 2. Scope

In: backend `species` table, seed procedure and data rules, `GET species/search`, `GET plants/{id}/care`, linking behavior (validation and limit copy), S16, care section component, care cache.

Out: the plant screens that host the species field and the care section (010); the alerts list (012); external species APIs at runtime; AI advice; humidity and daily precipitation limits (no verified source, stay `null`); manual limits editing (`OUT`).

## 3. Data rules (apply to every value in the catalog)

| Rule | Detail |
|------|--------|
| DR-1 | Numeric requirement fields are filled only from verified source data (FAO ECOCROP, CC BY 4.0). Unverified values stay `null`. No estimates, no values from memory. |
| DR-2 | Every species row has `source` (required) and `sourceRef` (record id or URL when available) and `license`. |
| DR-3 | Care notes, watering interval and sunlight text are curated by the team only with a cited source. Missing means `null`. |
| DR-4 | ECOCROP describes season-long conditions and annual precipitation; the alert engine compares daily forecasts. Therefore only temperature limits are mapped into alert limits in this version. The exact mapping rule (use survival limits, not optimum limits, to avoid false alarms) is confirmed after inspecting the dataset columns and recorded in `plan.md` (`OI-10`). |
| DR-5 | Attribution is displayed in the app (care caption `Source: {source}` and the "Data sources" dialog of spec 014). |
| DR-6 | Initial species (decision D-16): potato, quinoa, maize, barley, faba bean, oca, wheat, onion, tomato, carrot, with Spanish search aliases (papa, patata, quinua, maiz, cebada, haba, oca, trigo, cebolla, tomate, zanahoria). Scientific names are checked against ECOCROP. |

## 4. Contracts (full detail in `docs/api/backend-change-register.md`, BD-07 and BD-08)

| Call | Status | Summary |
|------|--------|---------|
| `GET species/search?q=&page=&limit=` | NEW (BD-07) | `q` 2-100 chars; matches common name, aliases, scientific name; `200 { species:[{id, commonName, scientificName, category}], pagination }`; 400 for an invalid query |
| `GET plants/{plantId}/care` | NEW (BD-08) | `200 { care:{ temperatureMinC, temperatureMaxC, humidityMinPercent, humidityMaxPercent, wateringIntervalDays, sunlight, notes, source, sourceRef } }` all nullable except `source`; `422 SPECIES_NOT_LINKED`; `404 PLANT_CARE_NOT_FOUND` |
| Linking | MODIFY (BD-08) | `speciesId` in `POST crops/{id}/plants` and `PATCH plants/{id}` is validated against the catalog (unknown -> 400 on `speciesId`) and copies non-null temperature, humidity and precipitation limits to `environmentRequirements`; unlinking removes limits that came from the species |

Domain: `Species(id, commonName, scientificName, category?)`, `PickedSpecies(speciesId, commonName, scientificName)`, `PlantCare(...)`. Room: `PlantCareEntity(plantId, json, fetchedAt)`.

## 5. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-009-01 | **[BACKEND]** `species` table and seed script producing the 10 initial species from a reviewed seed file; idempotent re-run (upsert by `id`). The seed file lives in the backend repository with provenance notes. |
| FR-009-02 | **[BACKEND]** `GET species/search` per BD-07 with accent- and case-insensitive matching, pagination and the validation of `q`. |
| FR-009-03 | **[BACKEND]** `GET plants/{id}/care` per BD-08 with the documented errors and read-access rules of plants. |
| FR-009-04 | **[BACKEND]** Linking behavior of BD-08, including the one-time migration that nulls unknown legacy `speciesId` values (after confirming there is no real data, risk R-6). |
| FR-009-05 | **S16** toolbar with back arrow and the search field in the bar (autofocus, hint "Search species"). Results list: common name (Card title), scientific name (Body small). Infinite scroll with `limit` 20. Debounce 400 ms; minimum 2 characters, otherwise helper "Type at least 2 characters". |
| FR-009-06 | S16 empty state: "No species found. You can continue without one." Errors: 400 invalid query -> inline helper; 502, 503 and network -> D-ERROR. |
| FR-009-07 | Tapping a result returns `PickedSpecies` through the previous entry's `SavedStateHandle` key `picked_species` and goes back. Back without a choice returns nothing. |
| FR-009-08 | **Care section component** (`CareSection`) with its own loading state, used by S15. Rows (hidden when the value is `null`): `water_drop` "Every {n} days"; `thermostat` temperature range; `humidity_percentage` humidity range; `wb_sunny` sunlight text; notes text; caption "Source: {source}". Range rule: both values -> `{min} - {max} °C` (or `%`); only one -> `Min {x}` or `Max {x}`; none -> row hidden. |
| FR-009-09 | Care errors do not block the screen: 422 `SPECIES_NOT_LINKED` shows "No species linked" and the button "Search species"; 404 `PLANT_CARE_NOT_FOUND` shows "No care data available for this species"; network with cache shows the cached care with `Updated {time}`. |
| FR-009-10 | `CareRepository.observeCare(plantId)` reads from Room and `refreshCare(plantId)` updates it; the cache is cleared when the species link changes. |
| FR-009-11 | If every care field except `source` is `null`, show the 404-style text rather than an empty section. |

## 6. Strings (English)

`species_search_title` "Search species"; `species_search_hint` "Search species"; `species_min_chars` "Type at least 2 characters"; `species_empty` "No species found. You can continue without one."; `care_title` "Care information"; `care_watering` "Every %1$d days"; `care_range_celsius` "%1$s - %2$s °C"; `care_range_percent` "%1$s - %2$s %%"; `care_min` "Min %1$s"; `care_max` "Max %1$s"; `care_source` "Source: %1$s"; `care_no_species` "No species linked"; `care_search_species` "Search species"; `care_no_data` "No care data available for this species".

## 7. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-009-01 | **[BACKEND]** The seed creates exactly the 10 species; every numeric field is either traceable to a cited ECOCROP record or `null`; every row has `source` and `license`; re-running the seed changes nothing. | Seed test plus data review signed off by the owner |
| AC-009-02 | **[BACKEND]** Search by `papa`, `Papa`, `PAPA`, `potato` and `solanum` finds potato; accents are ignored; `q` of 1 character returns 400; `limit` above 100 returns 400; pagination totals are correct. | Backend tests |
| AC-009-03 | **[BACKEND]** Linking an unknown `speciesId` returns 400 with detail on `speciesId`; linking a known species copies only non-null temperature and other limits; unlinking removes copied limits and keeps limits not set by the species. | Backend tests |
| AC-009-04 | **[BACKEND]** `GET plants/{id}/care` returns the documented body, `422 SPECIES_NOT_LINKED` for a plant without species and 403 or 404 for inaccessible plants. | Backend tests |
| AC-009-05 | **[BACKEND]** With a linked species that has temperature limits, `GET crops/{id}/alerts` evaluates them (the existing engine is unchanged). | Backend test with a stubbed forecast |
| AC-009-06 | S16 sends no request below 2 characters, debounces 400 ms, pages at 20, shows the empty text, and returns `PickedSpecies` on tap. | Unit plus manual |
| AC-009-07 | `CareSection` hides null rows, applies the range rule, always shows the source caption when data exists, and shows the two error texts for 422 and 404. | Unit plus manual |
| AC-009-08 | Offline the cached care shows with `Updated {time}`; changing the species clears the cache for that plant. | Unit |
| AC-009-09 | The attribution `Source: {source}` is visible whenever care data is shown. | Manual |

## 8. Dependencies and references

Upstream: 003 (database), 002 (components). Downstream: 010 (hosts species field and care), 012 (alerts need limits), 014 (attribution dialog).
References: UI Spec S15, S16; API guide sections 6 and 8 (`environmentRequirements`); register BD-07, BD-08; decision log D-15, D-16, D-29; change log UC-07, UC-08.
