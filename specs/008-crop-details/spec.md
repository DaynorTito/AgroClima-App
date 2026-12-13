---
id: 008
name: crop-details
status: Draft
priority: P0
type: Mobile only (uses BD-05 fields)
depends_on: [007]
optional_depends_on: [006]
screens: [S12 Crop Details shell]
backend_entries: [BD-05]
---

# 008 - Crop Details

## 1. Objective

Show one crop with its summary, photos, location and three tabs (Plants, Forecast, Advice), and own the actions that apply to the whole crop: edit, delete, and the "Crop created" prompt. The tab contents belong to other specs.

## 2. Scope

In: S12 shell, `CropDetailsViewModel`, header content, tab host, overflow menu, delete flow, "Crop created" dialog, role display.

Out: Plants tab content (010), Forecast tab content (011), Advice tab content (012), editing form (007).

## 3. Contracts

`GET crops/{id}` (EXISTING + BD-05): `CropDetail { id, name, description?, locationLatitude, locationLongitude, health, plants: UUID[], users: UUID[], activeAlerts, createdAt, lastUpdated, role, photos[] }`. `DELETE crops/{id}?deletePlants=true` (EXISTING). Errors: 400, 401, 403, 404.

Navigation arguments: `cropId` (required), `initialTab` (PLANTS default, FORECAST, ADVICE), `showCropCreated` (boolean).

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-008-01 | Toolbar: back arrow, title = crop name, overflow `more_vert`. The overflow (Edit crop, Delete crop) is shown only when `role` is Owner. |
| FR-008-02 | Header, top to bottom: photo carousel 200dp full width with page dots; uploaded photos are followed by local pending uploads until the server confirms them, and the crop placeholder appears only when neither list has photos; health chip; role caption "Owner" or "Member"; location line `location_on` + `{lat}, {lng}` with 2 decimals; description (hidden when empty); summary `{n} plants - {activeAlerts} active alerts` where n = `plants.size`; read-only map preview 160dp; tab layout. |
| FR-008-03 | Tabs: Plants (default), Forecast, Advice, in a `ViewPager2`. Each tab hosts a fragment owned by 010, 011 and 012. Until those exist, placeholder fragments are used. All tabs share one `CropDetailsViewModel` (crop id, role, coordinates). |
| FR-008-04 | Data: shown from Room first, refreshed from the network on entry and on pull to refresh. Pull to refresh also asks the active tab to refresh. `Updated {time}` follows 002. |
| FR-008-05 | Delete crop: dialog D-DELETE-CROP ("Delete crop?" / "This crop and all of its plants will be permanently deleted." with Cancel and Delete in the error color). Delete calls `CropRepository.deleteCrop`, navigates back to S09 and shows the snackbar "Crop deleted". |
| FR-008-06 | Edit crop opens S11 with the crop id. When S11 returns "Crop updated" the header and the active tab refresh. |
| FR-008-07 | When `showCropCreated` is true, show the dialog "Crop created" / "Do you want to add the first plant now?" with Later (stay) and Add plant (opens S13 with the crop id). The flag is consumed once and does not reappear after rotation. |
| FR-008-08 | Errors: 403 -> D-FORBIDDEN then back; 404 -> D-NOTFOUND then back; network or 5xx with cached data -> snackbar "Could not refresh. Showing saved data."; without cache -> error state with retry. |
| FR-008-09 | The selected tab survives rotation. |

## 5. Strings (English)

`crop_role_owner` "Owner"; `crop_role_member` "Member"; `crop_summary` "%1$d plants - %2$d active alerts"; `crop_menu_edit` "Edit crop"; `crop_menu_delete` "Delete crop"; `crop_dialog_delete_title` "Delete crop?"; `crop_dialog_delete_body` "This crop and all of its plants will be permanently deleted."; `crop_deleted` "Crop deleted"; `crop_created_title` "Crop created"; `crop_created_body` "Do you want to add the first plant now?"; `crop_created_later` "Later"; `crop_created_add_plant` "Add plant"; `tab_plants` "Plants"; `tab_forecast` "Forecast"; `tab_advice` "Advice".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-008-01 | Owner sees Edit and Delete in the overflow; Member sees no overflow. | Unit plus manual |
| AC-008-02 | Header shows every element of FR-008-02, displays pending photos in the carousel until uploaded, hides the description when empty, formats coordinates with 2 decimals, and shows the placeholder only when there are no uploaded or pending photos. | Unit plus manual |
| AC-008-03 | The summary line uses `plants.size` and `activeAlerts` exactly. | Unit |
| AC-008-04 | Tabs appear in the order Plants, Forecast, Advice; `initialTab` selects the first tab; the selection survives rotation. | Unit plus manual |
| AC-008-05 | Cached data appears immediately; refresh failure keeps it with the snackbar; no cache shows the error state. | Unit |
| AC-008-06 | Delete requires confirmation, calls `DELETE ...?deletePlants=true`, returns to S09 with "Crop deleted"; errors map to D-FORBIDDEN, D-NOTFOUND, D-ERROR. | Unit plus manual |
| AC-008-07 | The "Crop created" dialog appears once after creation, Add plant opens S13, Later closes it, and it does not return after rotation. | Unit plus manual |
| AC-008-08 | 403 and 404 on entry show the dialogs and navigate back. | Unit |
| AC-008-09 | After editing, the header shows the new values without leaving the screen. | Manual |
| AC-008-10 | Pull to refresh refreshes the header and the visible tab. | Manual |

## 7. Dependencies and references

Upstream: 007. Downstream: 010, 011, 012 (tab content). Backend: BD-05 (`role`, `photos`).
References: UI Spec S12, 4.6, 4.7; API guide section 5; decision log D-07; change log UC-18, UC-21.
