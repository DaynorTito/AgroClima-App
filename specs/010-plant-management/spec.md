---
id: 010
name: plant-management
status: Draft
priority: P0 (species and photo parts follow 009 and 006)
type: Mobile + Backend change (BD-04, BD-01)
depends_on: [008, 009]
optional_depends_on: [006]
screens: [Plants tab of S12, S13 Add Plant, S14 Edit Plant, S15 Plant Details]
backend_entries: [BD-01, BD-04, BD-13]
---

# 010 - Plant Management

## 1. Objective

List the plants of a crop, add one or several plants, edit them, see their details (photos, species, care) and delete them. A plant always belongs to a crop and inherits the crop's location (independent plants are out of scope).

## 2. Scope

In: Plants tab content, S13, S14, S15, plant repository, Room cache, species linking from S13, S14 and S15, photo handling through spec 006 components, plant deletion.

Out: species search screen and care section internals (009), photo components internals (006), plant health editing (`OUT`), editing environmental limits (`OUT`), `POST plants` and `GET plants` (`OUT`).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET crops/{id}/plants` | EXISTING + MODIFY (BD-13) | `page`, `limit`, optional `health`, `type`; item `CropPlant` (`id, name, description?, type, age?, locationLatitude, locationLongitude, health, cropId, speciesId?, species?{id,commonName,scientificName}, thumbnailUrl?, environmentRequirements?, createdAt, lastUpdated`) |
| `POST crops/{id}/plants` | EXISTING + MODIFY (BD-04) | body `{ plants:[{ name, type, description?, age?, speciesId? }] }` (no coordinates, so the plant inherits the crop location); response keeps `crop` and adds `plants:[{id,name,type,health,cropId}]` in request order |
| `GET plants/{id}` | EXISTING + MODIFY (BD-08) | `PlantDetail` with `photos[]`, `speciesId`, `species?{id,commonName,scientificName}`, `environmentRequirements` |
| `PATCH plants/{id}` | EXISTING + MODIFY (BD-01) | `name`, `description` (`null` clears), `type`, `age`, `speciesId` (`null` unlinks); never `health`, location or `cropId` |
| `DELETE plants/{id}` | EXISTING | `204`; photos are deleted too |
| Species and care | NEW | via 009 |
| Photos | EXISTING / NEW | via 006 |

Contract limits to respect: `age` is an integer in months (0 or more) and cannot be cleared once set; `type` is a free string of 1-50 characters; `speciesId` must exist in the catalog once BD-08 is live.

Room: `PlantEntity(id, cropId, name, description?, type, age?, health, speciesId?, photosJson?, lastUpdated, fetchedAt)`.

The owner approved extending the plant detail response with species display names so S15 can render an already-linked species without an unsupported client lookup. The contract addition is recorded under BD-08; no external taxonomy service is called at runtime.

## 4. Functional requirements

### Plants tab (inside S12)

| ID | Requirement |
|----|-------------|
| FR-010-01 | Row: first-photo thumbnail or the `eco` placeholder when there are no photos, plant name, `{type} - {age} months` (age omitted when null), health icon. Tap opens S15. Pull to refresh; infinite scroll with `limit` 20; data from Room with network refresh. |
| FR-010-02 | FAB `add` and the empty-state button "Add plant" open S13 with the crop id; both are hidden for Member role. Empty state text: "No plants yet". |

### S13 Add Plant

| ID | Requirement |
|----|-------------|
| FR-010-03 | Toolbar back arrow, title "Add plant". Fields: Name * (1-100); Type * (exposed dropdown Herbal, Tuber, Grain, Other; Other reveals text field "Plant type" with 1-50 characters); Age in months (number, integer 0 or more); Photos (optional, 006 row, hidden if 006 is deferred); Description (multiline, max 500, counter); optional Species section (label "Species", helper "Optional. Link a species for care information and alerts.", button "Search species", after a choice `{commonName} - {scientificName}` with a clear x icon; hidden if 009 is deferred). A plant can be saved without a species. |
| FR-010-04 | Buttons fixed at the bottom: "Save plant" (filled) and "Save and add another" (outlined), enabled when name and type are valid. `* Required` note. |
| FR-010-05 | Save sends `POST crops/{cropId}/plants` with one item (optional fields omitted when empty, no coordinates). The returned `plants[0].id` is used to enqueue the selected photos (006). |
| FR-010-06 | Save plant: back to the Plants tab with snackbar "Plant added". Save and add another: clear the form, keep the crop, snackbar "Plant added". |
| FR-010-07 | Errors: 400 -> map `details[].field` to the field (take the part after the last dot, for example `plants[0].name` -> `name`); 403 -> D-FORBIDDEN, 404 -> D-NOTFOUND (then back); network or 5xx -> D-ERROR and keep the form. Photo failures never undo the plant (006 snackbar). |

### S14 Edit Plant

| ID | Requirement |
|----|-------------|
| FR-010-08 | Same form, title "Edit plant", prefilled from `GET plants/{id}`. A stored type that is not one of the three dropdown values is shown as Other with its text. Existing photos appear as thumbnails with a remove icon (confirmation, then DELETE). |
| FR-010-09 | Save sends `PATCH plants/{id}` with only changed fields (`description` as `null` when cleared; `speciesId` as `null` when unlinked). `age` cannot be cleared: if the plant had an age the field must keep a valid number (validation message "Enter a whole number of months, 0 or more"). New photos go through 006. Success: back to S15 with "Plant updated". Errors 400, 403, 404 as in S13. |

### S15 Plant Details

| ID | Requirement |
|----|-------------|
| FR-010-10 | Toolbar back arrow, title = plant name, overflow (Edit plant, Delete plant) shown only when the crop role is Owner. Hero image 200dp (radius 12dp; carousel with dots when more than one photo; placeholder with the eco icon when none). Text button "Add photo" with `photo_camera` icon, hidden at 20 photos. |
| FR-010-11 | Content: health chip; summary `{type} - {age} months`; species line `{commonName} ({scientificName})` when linked, else "No species linked" with button "Search species"; description (hidden when empty); care section (009) loading in parallel. |
| FR-010-12 | Search species (from S13, S14 or S15) uses spec 009. On S15 a result triggers `PATCH plants/{id} { speciesId }`, then reloads the plant and the care section (the backend copies limits; the alert caches refresh next time alerts load). |
| FR-010-13 | Long press on a photo -> D-DELETE-PHOTO -> DELETE. Delete plant -> D-DELETE-PLANT ("Delete plant?" / "This plant and its photos will be permanently deleted.") -> `DELETE plants/{id}` -> back to S12 with snackbar "Plant deleted". |
| FR-010-14 | Errors: 403 D-FORBIDDEN, 404 D-NOTFOUND (then back); network with cache shows cached data and the snackbar. |
| FR-010-15 | After add, edit or delete, the crop details summary (plant count) refreshes (`CropRepository.refreshCrop`). |
| FR-010-16 | **[BACKEND]** BD-04 (`plants[]` in the bulk response) and BD-01 (`description` cleared with `null`). |

## 5. Strings (English)

`plants_empty` "No plants yet"; `plants_add` "Add plant"; `plant_summary` "%1$s - %2$d months"; `plant_add_title` "Add plant"; `plant_edit_title` "Edit plant"; `plant_name_label` "Name *"; `plant_type_label` "Type *"; `plant_type_herbal` "Herbal"; `plant_type_tuber` "Tuber"; `plant_type_grain` "Grain"; `plant_type_other` "Other"; `plant_type_other_label` "Plant type"; `plant_age_label` "Age (months)"; `plant_description_label` "Description"; `plant_species_label` "Species"; `plant_species_helper` "Optional. Link a species for care information and alerts."; `plant_save` "Save plant"; `plant_save_another` "Save and add another"; `plant_added` "Plant added"; `plant_updated` "Plant updated"; `plant_deleted` "Plant deleted"; `plant_age_error` "Enter a whole number of months, 0 or more"; `plant_type_error` "Select a type"; `plant_menu_edit` "Edit plant"; `plant_menu_delete` "Delete plant"; `plant_dialog_delete_title` "Delete plant?"; `plant_dialog_delete_body` "This plant and its photos will be permanently deleted."; `plant_add_photo` "Add photo".

The plant list thumbnail uses `plant_photo_description_for` for an uploaded image and `plant_photo_placeholder` for the placeholder.

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-010-01 | Plants tab rows show the earliest photo thumbnail or eco placeholder, name, `{type} - {age} months` (no age text when null) and health icon; tapping opens S15; paging at `limit` 20 stops at `total`. | Unit plus manual |
| AC-010-02 | The FAB and the empty-state button are hidden for Member; the empty text is "No plants yet". | Unit |
| AC-010-03 | Save is disabled until name (1-100) and type (1-50) are valid; "Other" requires the free text; age accepts 0 and rejects negatives and decimals; description limit 500. | Unit |
| AC-010-04 | The create request has no coordinates, omits empty optional fields including `speciesId` when no species was selected, and carries the chosen species id when present. | Unit (serialization and backend contract) |
| AC-010-05 | The photo upload is enqueued with `plants[0].id` from the response; if the response lacks `plants`, the plant is still created and the app reports the missing id instead of crashing. | Unit |
| AC-010-06 | Save plant returns to the tab with "Plant added"; Save and add another clears the form, keeps the crop and shows the snackbar. | Unit plus manual |
| AC-010-07 | 400 details such as `plants[0].name` mark the Name field; 403 and 404 show the dialogs and go back; 5xx keeps the form. | Unit |
| AC-010-08 | S14 prefills from the plant, maps custom types to Other, sends only changed fields, sends explicit `null` for a cleared description or an unlinked species, and never sends `health`, location or crop. | Unit |
| AC-010-09 | An existing age cannot be cleared on S14 (validation message). | Unit |
| AC-010-10 | S15 shows hero image or placeholder, health chip, summary, species line or "No species linked", description when present, and the care section; Edit and Delete appear only for Owner. | Unit plus manual |
| AC-010-11 | Linking a species from S15 sends `PATCH {speciesId}` and then reloads the plant and care. | Unit |
| AC-010-12 | Delete plant requires confirmation, calls DELETE, returns to S12 with "Plant deleted", and the crop plant count refreshes. | Unit plus manual |
| AC-010-13 | Offline the plants list and details show from Room with `Updated {time}`. | Manual |
| AC-010-14 | **[BACKEND]** BD-04, BD-01 and BD-13 behave as specified. | Backend tests |

## 7. Dependencies and references

Upstream: 008 (tab host, role, crop id). Optional: 006 (photo components), 009 (species, care). Downstream: 012 (alerts depend on plants with limits).
References: UI Spec S12 Plants tab, S13-S15, section 8; API guide sections 5, 6, 8; register BD-01, BD-04; decision log D-24; change log UC-15, UC-16, UC-18.
