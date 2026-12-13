---
id: 007
name: crop-management
status: Draft
priority: P0
type: Mobile + small Backend changes (BD-01, BD-05; BD-06 for photos)
depends_on: [003, 004]
optional_depends_on: [006]
screens: [S09 My Crops, S10 New Crop, S11 Edit Crop]
backend_entries: [BD-01, BD-05, BD-06]
---

# 007 - Crop Management

## 1. Objective

Let the user list, search, filter, sort, create (with optional draft), edit and delete crops. A crop has a name, an optional description, one geographic point, optional photos and a health state computed by the backend.

## 2. Scope

In: S09, S10, S11, crop repository (list, get, create, update, update location, delete), Room cache and drafts, role display in the list. The delete confirmation UI lives in spec 008 (S12 overflow menu); this spec provides `CropRepository.deleteCrop`.

Out: crop details screen (008), plants (010), sharing (`FUTURE`, D-07), crop health editing (`OUT`).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `GET crops` | EXISTING + MODIFY (BD-05) | Query `page`, `limit`, `health`, `q` (max 100), `sort` (`name`, `createdAt`, `lastUpdated`, prefix `-`). Item: `id, name, health, plantCount, role, createdAt, lastUpdated`; BD-05 adds `thumbnailUrl` |
| `POST crops` | EXISTING | `{ name, description?, locationLatitude, locationLongitude }` -> `201 { crop:{id,name,health} }`; 409 ALREADY_EXISTS |
| `GET crops/{id}` | EXISTING + MODIFY (BD-05) | `CropDetail` + `role`, `photos` |
| `PATCH crops/{id}` | EXISTING + MODIFY (BD-01) | `name?`, `description?` (`null` clears); owner only |
| `PUT crops/{id}/location` | EXISTING | both coordinates required; plants inheriting location follow |
| `DELETE crops/{id}?deletePlants=true` | EXISTING | `204`; owner only |
| Photos | NEW (BD-06) | via spec 006 |

Domain: `CropSummary(id, name, health, plantCount, role, createdAt, lastUpdated, thumbnailUrl?)`, `CropDetail(...)`, `CropRole { Owner, Member }`, `CropDraft(id, name, description, latitude?, longitude?, updatedAt)`.

Room: `CropEntity(id, name, description?, latitude?, longitude?, health, plantCount, role, createdAt, lastUpdated, thumbnailUrl?, activeAlerts?, photosJson?, fetchedAt)` and `CropDraftEntity(id UUID, name, description, latitude?, longitude?, updatedAt)`. Drafts keep no photos (D-33).

## 4. Functional requirements

### S09 My Crops

| ID | Requirement |
|----|-------------|
| FR-007-01 | Toolbar title "My crops" (root tab). Search field (hint "Search crop", max 100 characters, debounce 400 ms, sent as `q`). Sort icon `filter_list` opens a bottom sheet with: Last updated (default, `-lastUpdated`), Name A-Z (`name`), Name Z-A (`-name`), Newest (`-createdAt`), Oldest (`createdAt`). |
| FR-007-02 | Single-select chips in a horizontally scrollable row: All, Healthy, Monitoring, Warning, Emergency (the `health` filter) and `Drafts (n)` where n is the local draft count. |
| FR-007-03 | Crop card: 56dp thumbnail (first photo, or the crop placeholder), name (Card title), health chip, `{plantCount} plants`, `Updated {relative time}`. When `role` is Member a small "Member" label is shown; owners show no label in the list (the role is always shown in the details screen). |
| FR-007-04 | Draft card (under the Drafts chip): dashed border, badge `Draft`, name or "Untitled crop", text "Not saved to your account", buttons Continue and Delete. Delete asks "Delete draft?" with Cancel and Delete, then removes the row. Continue opens S10 prefilled. |
| FR-007-05 | FAB `add` opens S10 (empty). |
| FR-007-06 | Pull to refresh; infinite scroll (next page when 5 items from the end, stop at `pagination.total`); chip, search or sort changes reload from page 1. |
| FR-007-07 | Empty states: no crops "You have no crops yet" with button "Create your first crop"; no search results "No crops match your search"; no drafts "No drafts". Loading and error states from spec 002. |
| FR-007-08 | The list renders from Room. Each fetched page is upserted. The screen queries Room with the active filter, search and sort, so it works offline with what was cached and shows `Updated {time}`. The cache is pruned only when a default-query refresh has loaded the whole list (`loaded >= total`) or after a delete made by this app. |
| FR-007-09 | A failed refresh with cached rows shows the snackbar "Could not refresh. Showing saved data."; with no cache it shows the error state. |

### S10 New Crop

| ID | Requirement |
|----|-------------|
| FR-007-10 | Toolbar back arrow, title "New crop". Fields: Name * (1-100), Description (multiline, 3 lines visible growing to 6, max 500, counter `n/500`), Photos (optional, `PhotoPickerRow` from 006, hidden entirely if 006 is not implemented), Location * (map preview 180dp; tap opens S05 in CROP_PICK mode), button "Use my current location", button "Choose on map". Default location: the user's saved profile location. |
| FR-007-11 | "Save crop" is enabled when name and location are valid. "Save as draft" is enabled when any field has content. `* Required` note; primary actions fixed at the bottom. |
| FR-007-12 | Save crop: `POST crops` (description omitted when empty). On success: delete the source draft if any; enqueue photo uploads for the new crop id (006); open S12 on the Plants tab and show the dialog "Crop created" / "Do you want to add the first plant now?" with Later and Add plant (the dialog is owned by 008). |
| FR-007-13 | Errors: 409 -> error on Name "You already have a crop with this name"; 400 -> `details[].field` under matching fields; network or 5xx -> D-ERROR and the form is kept. |
| FR-007-14 | Back with unsaved changes opens D-DRAFT ("Save as draft?" / "Your changes have not been saved." with Discard, Save draft, Keep editing). Save draft stores the draft in Room, returns to S09 and shows "Draft saved". |
| FR-007-15 | Form state survives rotation and process recreation (ViewModel and `SavedStateHandle`). |

### S11 Edit Crop

| ID | Requirement |
|----|-------------|
| FR-007-16 | Same form without the draft button, title "Edit crop", prefilled from `GET crops/{id}` (cache first). Only the owner can open it; members never see the entry point. |
| FR-007-17 | Save sends only changed fields: `PATCH crops/{id}` with `name` and/or `description` (`null` when the user cleared the description); if the location changed `PUT crops/{id}/location`. Photo changes go through spec 006 (add new, delete existing with confirmation). |
| FR-007-18 | Success: back to S12 with the snackbar "Crop updated"; invalidate the crop forecast cache (011) and refresh the plants list. Errors: 400, 409 as in S10; 403 D-FORBIDDEN and 404 D-NOTFOUND (then navigate back). |
| FR-007-19 | `CropRepository.deleteCrop(id)` calls `DELETE crops/{id}?deletePlants=true` and removes the crop and its cached plants from Room. |

### Cross-cutting

| ID | Requirement |
|----|-------------|
| FR-007-20 | **[BACKEND]** BD-01 (clear `description` with `null`), BD-05 (`role`, `photos`, `thumbnailUrl`), BD-06 (crop photos). |
| FR-007-21 | A logout cleaner clears crops and drafts (registered through the 003 mechanism; Room `clearAllTables` already covers them). |

## 5. Strings (English)

`crops_title` "My crops"; `crops_search_hint` "Search crop"; `crops_sort_last_updated` "Last updated"; `crops_sort_name_az` "Name A-Z"; `crops_sort_name_za` "Name Z-A"; `crops_sort_newest` "Newest"; `crops_sort_oldest` "Oldest"; `crops_chip_all` "All"; `crops_chip_drafts` "Drafts (%1$d)"; `crops_plant_count` "%1$d plants"; `crops_updated` "Updated %1$s"; `crops_role_member` "Member"; `crops_empty` "You have no crops yet"; `crops_empty_action` "Create your first crop"; `crops_no_results` "No crops match your search"; `crops_no_drafts` "No drafts"; `draft_badge` "Draft"; `draft_untitled` "Untitled crop"; `draft_not_saved` "Not saved to your account"; `draft_delete_title` "Delete draft?"; `draft_saved` "Draft saved"; `crop_new_title` "New crop"; `crop_edit_title` "Edit crop"; `crop_name_label` "Name *"; `crop_description_label` "Description"; `crop_location_label` "Location *"; `crop_use_current_location` "Use my current location"; `crop_choose_on_map` "Choose on map"; `crop_save` "Save crop"; `crop_save_draft` "Save as draft"; `crop_error_duplicate` "You already have a crop with this name"; `crop_updated` "Crop updated"; `crop_current_location_unavailable` "Current location is unavailable. Turn on device location and try again, or choose a point on the map."; `draft_dialog_title` "Save as draft?"; `draft_dialog_body` "Your changes have not been saved."; `draft_discard` "Discard"; `draft_keep_editing` "Keep editing".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-007-01 | Search sends `q` after 400 ms and at most 100 characters; each sort option sends the exact `sort` value; each health chip sends `health`; any change restarts at page 1. | Unit (MockWebServer) |
| AC-007-02 | Infinite scroll requests the next page at 5 items from the end and stops when loaded equals `total`. | Unit |
| AC-007-03 | Card shows thumbnail or placeholder, health chip with icon and text, plant count, relative update time; a Member crop shows the Member label and an Owner crop does not. | Unit plus manual |
| AC-007-04 | Drafts chip shows the correct count; Continue prefills S10; Delete asks for confirmation and removes the draft. | Unit plus manual |
| AC-007-05 | Offline (airplane mode) the list shows cached crops with `Updated {time}`; a refresh failure shows the snackbar and no dialog; with an empty cache it shows the error state. | Manual plus unit |
| AC-007-06 | Cache pruning removes a server-deleted crop only after a full default-query refresh. | Unit |
| AC-007-07 | Save crop is disabled for an empty name, a name over 100 characters or a missing location; description counter shows `n/500` and blocks above 500. | Unit |
| AC-007-08 | `POST crops` body omits `description` when empty; success deletes the source draft, opens S12 Plants tab and shows the "Crop created" dialog. | Unit plus manual |
| AC-007-09 | 409 marks Name with the exact message; 400 marks the fields from `details`; 5xx and network show D-ERROR and keep the form. | Unit |
| AC-007-10 | Back with changes shows D-DRAFT with three actions; Save draft persists name, description and location and shows "Draft saved". | Unit plus manual |
| AC-007-11 | S10 defaults the location to the profile location; "Use my current location" and "Choose on map" both update the preview. | Manual |
| AC-007-12 | S11 sends only changed fields; clearing the description sends explicit `null`; a changed location triggers `PUT crops/{id}/location`. | Unit |
| AC-007-13 | 403 and 404 on S11 show D-FORBIDDEN and D-NOTFOUND and navigate back. | Unit |
| AC-007-14 | `deleteCrop` calls the right URL and removes the crop and its plants from Room. | Unit |
| AC-007-15 | Rotation keeps the S10 form values, scroll and chip selection on S09. | Manual |
| AC-007-16 | **[BACKEND]** BD-01 and BD-05 behave as specified in the register (clearing with `null`, `role`, `thumbnailUrl`, `photos`). | Backend tests |

## 7. Dependencies and references

Upstream: 003 (profile location, session), 004 (CROP_PICK and preview), 006 optional. Downstream: 008 (S12), 011 (cache invalidation), 013 (recent crops), 010.
References: UI Spec S09, S10, S11, sections 4.4-4.7, 8; API guide section 5; constitution `C-ARCH-11`, `C-DATA-05`; decision log D-07, D-08, D-33; change log UC-05, UC-16, UC-18, UC-22.
