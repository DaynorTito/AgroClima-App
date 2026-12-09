# 008 - Crop Details: Implementation Plan

## Technical context

Build S12 as an XML Fragment with ViewBinding and Navigation Safe Args. `CropDetailsViewModel` observes `CropRepository` cache first and refreshes the selected crop. The Plants, Forecast and Advice tabs are owned by specs 010-012; until their implementations are available, each tab remains an explicit placeholder.

The backend's role/photos fields are covered by accepted BD-05 and remain integration-pending. Since optional photo feature 006 is excluded, render a static crop placeholder rather than adding image-loading behavior.

## Implementation sequence

1. Add S12 navigation arguments and `CropDetailsViewModel` with cached detail, refresh/delete actions and one-shot events.
2. Build the header, location preview, role/health/summary, owner-only menu and tab host.
3. Implement crop delete confirmation, edit result refresh and the one-time crop-created prompt.
4. Keep child tab refresh/navigation contracts explicit for specs 010-012 and verify the placeholder implementation until those specs land.
5. Map all ACs to automated or manual evidence; do not mark the spec complete before device checks.

## Validation strategy

- ViewModel tests with hand-written fake `CropRepository` for cache/error, delete and dialog state.
- Navigation/build checks for Safe Args arguments and back-stack behavior.
- `:app:assembleDebug`, `:app:testDebugUnitTest`, and `:app:compileDebugAndroidTestKotlin`.
- Manual checks for light/dark, owner/member menus, tab retention, map preview, dialogs and refresh.

## References and constraints

- `spec.md`, constitution `C-ARCH-*`, `C-UI-*`, `C-DATA-05`, `C-TEST-*`.
- UI Spec S12 and sections 4.6-4.7; API guide section 5.
- Backend register BD-05; D-07; UI change log UC-18 and UC-21.
- Upstream spec 007; child tabs are owned by 010, 011 and 012.
