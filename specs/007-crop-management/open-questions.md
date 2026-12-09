# 007 - Crop Management: Open Questions

## OQ-007-01 - Offline sorting by creation time (Resolved)

S09 offers the `Newest` (`-createdAt`) and `Oldest` (`createdAt`) sort options, and FR-007-08 requires the active sort to work from Room. However, the documented `GET /crops` `CropSummary` contains `lastUpdated` but not `createdAt`, and the Room shape in this spec also omits `createdAt`. An offline client cannot reproduce creation-time ordering for summary rows without additional server data.

Resolution: the owner approved adding required `createdAt: ISODateTime` to `CropSummary` in BD-05. The mobile cache stores it and sorts locally by that value. Do not substitute `lastUpdated`.
