---
id: 006
name: media-photos
status: Draft
priority: P1
type: Mobile + Backend (BD-06 for crops; plant photos EXISTING)
depends_on: [001, 002, 003]
backend_entries: [BD-06]
---

# 006 - Photos: Capture, Upload Queue and Placeholders

## 1. Objective

Give crops and plants a photo array: take pictures with the device camera or choose them from the gallery, prepare them (size, format), upload them reliably in the background with retries, and show a default placeholder when there are none. This spec delivers the reusable pieces; screens (007, 008, 010) plug them in.

## 2. Scope

In: image capture and selection, image preparation, local pending store, `PhotoUploadWorker` (WorkManager), thumbnail row component, photo carousel component, placeholders, delete of uploaded photos, error presentation, backend crop photo endpoints (BD-06).

Out: the screens that host the components; drafts do not keep photos (decision D-33).

## 3. Contracts

| Call | Status | Notes |
|------|--------|-------|
| `POST plants/{plantId}/photos` | EXISTING | multipart field `photos`, 1 to 5 JPEG or PNG files, max 5 MiB each, 20 photos per plant. `201 { photos: Photo[] }` |
| `DELETE plants/{plantId}/photos/{photoId}` | EXISTING | `204` |
| `POST crops/{cropId}/photos` | NEW (BD-06) | Same rules and response as plants; owner only |
| `DELETE crops/{cropId}/photos/{photoId}` | NEW (BD-06) | `204`; owner only |

`Photo` = `{ id: UUID, url: String, createdAt: Instant }` (risk R-3: confirm the plant response uses these fields). Errors: 400, 401, 403, 404, 413 PAYLOAD_TOO_LARGE, 422 BUSINESS_RULE_VIOLATION (limit), 502 PHOTO_STORAGE_ERROR, 503 PHOTO_STORAGE_NOT_CONFIGURED.

Room entity `PendingUploadEntity`: `id` (UUID), `ownerType` (CROP or PLANT), `ownerId`, `filePath` (app-private), `status` (PENDING, FAILED), `attempts`, `lastErrorCode`, `createdAt`.

## 4. Functional requirements

| ID | Requirement |
|----|-------------|
| FR-006-01 | **Camera**: the system camera app is launched with `TakePicture` writing to a `FileProvider` URI in app-private storage. The app does not declare the `CAMERA` permission. The manifest declares a `queries` entry for `ACTION_IMAGE_CAPTURE`; if no camera app exists the option is hidden. |
| FR-006-02 | **Gallery**: Android Photo Picker with multiple selection; maximum selectable items = min(5, remaining slots). No storage permission. |
| FR-006-03 | **Preparation** (off the main thread): read with downsampling, apply EXIF orientation, resize so the longest side is at most 1600 px, encode as JPEG starting at quality 85 and lowering to 60 in steps until the file is at most 5 MiB (then reduce the size further). Re-encoding removes EXIF metadata including location. PNG input is converted to JPEG. |
| FR-006-04 | Prepared files are stored in `files/pending_photos/` and registered as `PendingUploadEntity` rows only when an owner id exists. Before that, the host screen holds the file list in its ViewModel. |
| FR-006-05 | **Thumbnail row component** (`PhotoPickerRow`): 72dp square thumbnails (8dp radius), leading `+` tile, remove (x) icon 24dp at the top-right corner of each thumbnail, shows uploaded photos and not-yet-uploaded files together. Tapping `+` offers Take photo or Choose from gallery. |
| FR-006-06 | **Photo carousel component** (`PhotoCarousel`): pager with page dots, `centerCrop`, height by host (200dp); can render uploaded remote photos and local pending uploads in order; shows the owner-specific placeholder when both lists are empty (grass icon for crops, eco icon for plants on `surface_variant`, 64dp). |
| FR-006-07 | `PhotoRepository.enqueueUploads(ownerType, ownerId, files)` inserts pending rows and schedules `PhotoUploadWorker` as unique work `photo-upload-{ownerType}-{ownerId}` (policy APPEND_OR_REPLACE). |
| FR-006-08 | **Worker**: constraint `NetworkType.CONNECTED`; takes up to 5 pending rows of the owner per request; builds the multipart body with repeated field `photos`; on 201 deletes the rows and the local files and notifies the repository to refresh the owner. Backoff exponential from 30 s; at most 5 attempts per row, after which the row becomes FAILED. |
| FR-006-09 | Worker result by error: network, 5xx, 502, 503 -> `Result.retry()`; 400 and 413 -> rows FAILED (no retry); 422 -> rows FAILED with the limit message; 403 and 404 -> rows and files deleted (owner gone or not allowed); 401 session errors -> `Result.failure()` and the session flow of spec 001 runs. The worker never reports success unless the server returned 201. |
| FR-006-10 | Failed uploads are surfaced with the snackbar "Photos could not be uploaded. Try again." and action Retry, which re-enqueues FAILED rows (attempts reset). A pending/failed count is observable per owner. |
| FR-006-11 | **Delete uploaded photo**: confirm dialog D-DELETE-PHOTO ("Delete photo?" / "This photo will be permanently deleted."), then the DELETE call; success removes it from the list. Pending (not yet uploaded) files are removed locally without a dialog or API call. |
| FR-006-12 | Limits on the client: at most 5 per selection and 20 total per owner (uploaded + pending); at the limit the add control is hidden or disabled. |
| FR-006-13 | Image loading uses Glide with the placeholder and an error drawable; thumbnails request a downsized bitmap. |
| FR-006-14 | A `LocalDataCleaner` deletes `pending_photos/`, clears `PendingUploadEntity` and cancels all `photo-upload-*` work on logout. |
| FR-006-15 | **[BACKEND]** BD-06: crop photo endpoints, `Photo` schema shared with plants, `CropDetail.photos`, `CropSummary.thumbnailUrl` (see the register). |

## 5. Strings (English)

`photo_add` "Add photo"; `photo_take` "Take photo"; `photo_choose` "Choose from gallery"; `photo_remove_cd` "Remove photo"; `photo_upload_failed` "Photos could not be uploaded. Try again."; `photo_dialog_delete_title` "Delete photo?"; `photo_dialog_delete_body` "This photo will be permanently deleted."; `photo_error_too_large` "A photo is larger than 5 MB"; `photo_error_limit` "You reached the limit of 20 photos"; `photo_error_type` "Choose a JPEG or PNG image"; `photo_uploaded` "Photo uploaded".

## 6. Acceptance criteria

| ID | Criterion | Verification |
|----|-----------|--------------|
| AC-006-01 | The camera flow returns a file in app-private storage; the manifest has no `CAMERA` permission; the option is hidden when no camera app resolves. | Manual plus manifest review |
| AC-006-02 | The picker never allows more items than min(5, remaining slots). | Unit |
| AC-006-03 | Preparation: a 12 MP photo becomes at most 1600 px on the longest side, JPEG, at most 5 MiB, correct orientation, no EXIF location. | Instrumented plus sample images |
| AC-006-04 | `enqueueUploads` creates rows and exactly one unique work per owner; calling twice appends and does not duplicate the work. | Unit with WorkManager test driver |
| AC-006-05 | Worker with a 201 deletes rows and files and returns success. | Unit (MockWebServer) |
| AC-006-06 | Worker returns retry for network, 500, 502, 503; rows FAILED after 5 attempts. | Unit |
| AC-006-07 | Worker returns failure and marks FAILED for 400, 413 and 422; deletes rows for 403 and 404. | Unit |
| AC-006-08 | The request body uses the repeated field `photos`, 1 to 5 files, no manual `Content-Type` boundary. | Unit |
| AC-006-09 | Retry from the snackbar re-enqueues FAILED rows and resets attempts. | Unit |
| AC-006-10 | Deleting an uploaded photo asks for confirmation then calls DELETE; deleting a pending file makes no API call. | Unit |
| AC-006-11 | At 20 photos (uploaded + pending) the add control is unavailable. | Unit |
| AC-006-12 | `PhotoCarousel` displays local pending uploads in the hero while upload is in progress and shows the crop placeholder (grass) or plant placeholder (eco) only when no uploaded or pending photos exist, in light and dark. | Manual (gallery or host screen) |
| AC-006-13 | Logout deletes pending files and rows and cancels the work. | Instrumented |
| AC-006-14 | **[BACKEND]** Crop photo endpoints satisfy BD-06 including owner-only access, limits and deletion of stored images when a crop is deleted. | Backend tests plus Swagger |
| AC-006-15 | Upload survives app restart: pending rows resume after process death and reboot of the app. | Manual |

## 7. Dependencies and references

Upstream: 001, 002, 003 (database, cleaners). Downstream: 007, 008, 010. Backend: BD-06.
References: UI Spec S10-S15 photo sections, 2.4; API guide section 6 (photos); constitution `C-BG-*`, `C-UI-08`; decision log D-11, D-13; change log UC-05, UC-06, UC-22.
