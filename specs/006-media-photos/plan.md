# 006 - Media Photos: Implementation Plan

## Technical context

Implement reusable photo capture, gallery selection, preparation, queueing, upload, deletion and placeholder components for crops and plants. The app is XML/ViewBinding/Fragments with manual `AppContainer` dependency injection, `StateFlow` ViewModels and Room persistence.

Plant photo endpoints exist; crop photo endpoints are `NEW` under BD-06 and must not be implemented as `NEW` until the backend change register entry is read and the backend contract is implemented or marked accepted for mobile integration.

## Implementation sequence

1. Add photo domain models, the pending-upload Room entity/DAO/database migration and a repository interface plus implementation.
2. Add image preparation, `FileProvider` camera handling, Photo Picker gallery handling, limits and the shared thumbnail and carousel components. The carousel accepts both uploaded URLs and local pending files so a host can show photos while uploads are queued.
3. Add `PhotoUploadWorker`, unique owner work scheduling, retry/error behavior, logout cleanup and observable pending/failed counts.
4. Add uploaded-photo deletion, pending-file removal, retry UI, Glide loading and crop/plant placeholders.
5. Implement BD-06 only in the backend repository and update Swagger/API guide/change-register status when the backend contract is available.
6. Map every AC to automated or manual evidence and keep the spec Draft until mobile and backend checks pass.

## Validation strategy

- Unit tests: picker limits, image preparation, repository enqueue/scheduling, worker status and result mapping, retry reset, delete behavior and limit state.
- Instrumented tests: process/restart upload recovery, logout cleanup and representative image orientation/size/EXIF checks.
- MockWebServer tests: repeated `photos` multipart fields, 201 success, retryable and terminal HTTP statuses, and 401 session behavior.
- Manual tests: camera/gallery flows, placeholders in light/dark, add/remove controls at limits, restart/reboot recovery and light/dark rendering.
- Build checks: `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:compileDebugAndroidTestKotlin`.

## References and constraints

- `spec.md`, constitution `C-BG-*`, `C-DATA-*`, `C-NET-*`, `C-SEC-*`, `C-UI-08`, `C-TEST-*`.
- UI Spec sections S10-S15 and section 2.4.
- API guide photo endpoints and the backend change register.
- Decision log D-11 and D-13; UI change log UC-05, UC-06 and UC-22.
- Upstream specs 001, 002 and 003; downstream specs 007, 008 and 010.
