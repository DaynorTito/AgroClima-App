# 008 - Crop Details: Implementation Plan

## Technical context

Keep S12 as an XML/ViewBinding Fragment with its existing `CropDetailsViewModel`, Safe Args, `ViewPager2`, and shared crop repository. The shell owns crop-level state and actions; Plants, Forecast, and Advice tab content is supplied by specs 010, 011, and 012. Keep pull-to-refresh routed to the active child tab without coupling the shell to its repository.

## Implementation sequence

1. Verify the existing crop-detail state, navigation arguments, cache-first rendering, and owner/member actions.
2. Complete the S12 header, coordinate formatting, map preview, summary, one-shot created prompt, and result handling. Show queued local crop photos in the hero carousel until upload refreshes the server photo list.
3. Add a lifecycle-safe pager contract so the active child tab can receive refresh and crop context.
4. Keep placeholders only for tabs whose owning specs are not implemented yet.

## Validation strategy

After implementation of all requested features, run focused unit tests, Android test compilation, debug assembly, and available instrumented/manual checks. Do not mark manual or backend acceptance criteria complete without evidence.

## References and constraints

- `spec.md`, spec 007 plan/tasks, constitution's XML/ViewBinding, Navigation, MVVM, Room, and lifecycle requirements.
- UI change log UC-18, UC-21; decision log D-07 and D-40; API guide section 5.
