# Open Questions

## OQ-010-01: Resolve species names for existing linked plants — Resolved

The S15 requirement asks for a linked species' common and scientific names. The current `GET /plants/{plantId}` contract and backend presenter return only `speciesId`; the catalog has search-by-query but no lookup-by-id endpoint. The mobile app cannot reconstruct those names for an existing plant without inventing data or making an unsupported query.

Resolution: the owner authorized implementing BD-07/BD-08 and extending the plant detail response with linked species' common and scientific names. Use the approved FAO ECOCROP-backed local catalog; do not make runtime taxonomy requests. Unverified agronomic limits remain null.
