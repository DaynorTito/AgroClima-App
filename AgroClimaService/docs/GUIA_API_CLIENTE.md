# AgroClima API Client Integration Guide

UPDATE THIS DOCUMENTATIONS DEPENDING ON MODIFICACION NEW FEATURES OR UPDATES ABOUT APIS FUNCTIONALITY

This guide describes the HTTP contract implemented by the service, including authentication, validation, responses, and errors. It is written so that an AI agent or developer can implement a client without having to infer fields from the Swagger interface.

## 1. Base URL and transport

- Local base URL: `http://localhost:3000/api/v1`.
- Append the business endpoints in this guide to that base URL.
- The API uses HTTP and JSON. For requests with a JSON body, send `Content-Type: application/json` and encode numbers and booleans as JSON values, not strings.
- `Accept: application/json` is recommended. Business JSON responses use `application/json`.
- Protected endpoints require `Authorization: Bearer <JWT>`. Login and registration are public.
- Do not send a body with `GET` or `DELETE`. A `204 No Content` response has no body; the client must not try to parse it as JSON.
- The maximum accepted JSON body size is 100 KB. Malformed JSON returns `400`; a larger body returns `413`.
- Send UUIDs as strings, for example `5c8a9e3b-13d1-4ef0-9e7b-8b6538b001ac`.
- Input strings are trimmed by validators that use `readString`. Passwords are not trimmed. Coordinates must be finite JSON numbers.

## 2. Response conventions

### Successful JSON responses

Unless an endpoint specifies an exception, business JSON responses use this envelope:

```json
{
  "message": "Informational success message",
  "error": null,
  "resource": {}
}
```

`message` is informational text, not a stable code for application logic. `error` is `null` on success. The resource property name depends on the operation (`user`, `crop`, `plants`, etc.). Do not assume every response uses the same resource property.

### Error responses

Application errors use this shape:

```json
{
  "message": "Validation failed",
  "error": {
    "code": "VALIDATION_ERROR",
    "details": [
      { "field": "locationLatitude", "issue": "Required" }
    ]
  }
}
```

`error.details` is present only when the error includes details. It is usually an array of objects with `field` and `issue` (both strings). Clients should branch on the HTTP status and `error.code`, not the `message` text.

### Optional and nullable fields

- A nullable response field may be `null`; examples include `city`, `country`, `description`, `cropId`, `speciesId`, or `environmentRequirements`, depending on the resource. Presenters include the documented keys even when their values are null.
- In request bodies, omitting a field usually means "leave it unchanged" in an update.
- `environmentRequirements: null` removes environmental limits in a plant update.
- `cropId: null` in `PATCH /plants/{plantId}` unlinks the plant from its crop.
- For `PATCH /users/me`, `PATCH /crops/{cropId}`, and `PATCH /plants/{plantId}`, omitting an optional text field leaves it unchanged and sending explicit `null` clears it. Empty strings are invalid; use `null` to clear.
- The output schemas below describe presenter fields. Fields that may be null are marked `T | null`; timestamps are ISO 8601 strings.

## 3. Shared types and values

| Concept | Type and values |
| --- | --- |
| `id`, `cropId`, `plantId`, `userId`, `photoId` | UUID string when used as an identifier. `cropId` may accept `null` in certain request bodies. |
| Date/time | ISO 8601 UTC string, for example `2026-12-05T12:30:00.000Z`. |
| Forecast date | `YYYY-MM-DD` string. |
| Latitude | Number from `-90` to `90`, inclusive. |
| Longitude | Number from `-180` to `180`, inclusive. |
| `health` | `Healthy`, `Monitoring`, `Warning`, or `Emergency`. |
| `minUrgency` | `low`, `medium`, `high`, or `so_high`. |
| Pagination | `page`: integer >= 1, default `1`. `limit`: integer from `1` to `100`, default `20`. Send them as decimal query strings. |
| Sorting | `sort=<field>` sorts ascending; `sort=-<field>` sorts descending. Do not use `field:DESC`; that format shown in the Swagger example is not accepted by the runtime validator. |
| Search `q` | Non-empty string, trimmed, with a maximum length of 100 characters. |

Paginated lists return `pagination: { page: number, limit: number, total: number }`; `total` is the total number of matching records, not the number of items on the current page.

## 4. Authentication and account

### `POST /auth/login` - log in

- Authentication: none.
- Headers: `Content-Type: application/json`.
- Required body:

```json
{ "usernameEmail": "person@example.com", "password": "secret" }
```

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `usernameEmail` | string | Yes | Non-empty, maximum 255 characters. Normalized to lowercase. Despite the field name suggesting an email, the runtime also accepts the account username. |
| `password` | string | Yes | Non-empty, maximum 128 characters; it is not trimmed, and the password complexity rule is not applied during login. |

- `200`: `{ message: string, error: null, user: { id: UUID, usernameEmail: string }, token: string }`.
- `400 VALIDATION_ERROR`: a field is missing or invalid.
- `401 INVALID_CREDENTIALS`: the identifier or password is incorrect.
- `429 RATE_LIMITED`: the failed-attempt limit was reached. Default: 10 failures in 15 minutes; deployments can change this.

Store `token` and send it as a Bearer token to protected operations. If a protected endpoint returns `401 UNAUTHORIZED`, start a new session by logging in; this contract does not provide a refresh token.

### `POST /users` - register a user

- Authentication: none.
- Headers: `Content-Type: application/json`.
- Body:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `firstName` | string | Yes | 1-50 characters. |
| `lastName` | string | Yes | 1-50 characters. |
| `usernameEmail` | string | Yes | Valid email or an alphanumeric username of 3-30 characters; maximum 255 characters. Normalized to lowercase. |
| `password` | string | Yes | 8-128 characters, including at least one uppercase letter, one lowercase letter, one digit, and one symbol. |
| `alerts` | boolean | No | Defaults to `true`. |
| `locationLatitude` | number | Yes | -90 to 90. |
| `locationLongitude` | number | Yes | -180 to 180. |
| `city` | string | No | Up to 100 characters. |
| `country` | string | No | Up to 100 characters. |

- `201`: `{ message, error: null, user: { id: UUID, usernameEmail: string } }`.
- `400 VALIDATION_ERROR`; `409 ALREADY_EXISTS` if the username or email is already registered.
- Registration does not return a JWT; call login afterward.

### `GET /users/me` - get my profile

- Authentication: Bearer token required. No query parameters or body.
- `200`: `{ message, error: null, user: Profile }`.
- `Profile`: `id: UUID`, `firstName: string`, `lastName: string`, `usernameEmail: string`, `alerts: boolean`, `locationLatitude: number`, `locationLongitude: number`, `city: string | null`, `country: string | null`, `createdAt: ISODateTime`.
- `401 UNAUTHORIZED` if the JWT is missing, expired, or invalid.

### `PATCH /users/me` - update my profile

- Authentication: Bearer token required. Header `Content-Type: application/json`.
- Send at least one field; partial combinations are allowed. Unknown fields return `400`.
- Allowed body: `firstName?: string` (1-50), `lastName?: string` (1-50), `alerts?: boolean`, `city?: string` (up to 100), `country?: string` (up to 100).
- Omitting `city` or `country` leaves the value unchanged; `null` is treated as absent and cannot be used to clear it.
- `200`: same envelope and `Profile` object as `GET /users/me`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `DELETE /users/me` - delete my account

- Authentication: Bearer token required. No body or query parameters.
- `204`: empty body.
- `401 UNAUTHORIZED`; `404 NOT_FOUND` if the account no longer exists.

### `PUT /users/me/password` - change my password

- Authentication: Bearer token required. Header `Content-Type: application/json`.
- Body: `currentPassword: string`, non-empty and maximum 128 characters; `newPassword: string` must follow the registration complexity rules (8-128 characters, uppercase, lowercase, digit, and symbol).
- `200`: `{ message, error: null, user: { id: UUID, usernameEmail: string } }`. No new token is returned.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED` for an invalid session or `INVALID_CREDENTIALS` if the current password does not match; `422 BUSINESS_RULE_VIOLATION` if the new password is the same as the current password.

### `PUT /users/me/location` - change my location

- Authentication: Bearer token required. Header `Content-Type: application/json`.
- Required body fields: `locationLatitude: number` (-90..90), `locationLongitude: number` (-180..180). Optional: `city?: string` and `country?: string`, each up to 100 characters.
- `200`: `{ message, error: null, user: { id: UUID, usernameEmail: string, locationLatitude: number, locationLongitude: number, city: string | null, country: string | null } }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `GET /users/me/forecast` - get a forecast for my location

- Authentication: Bearer token required. No body.
- Optional query: use `days=1` through `days=16`, or `range=day|week`; they cannot be combined. If neither is sent, the request defaults to `range=day` and returns one day. `range=week` is equivalent to 7 days.
- `200`: `{ message, error: null, forecast: Forecast }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `503 WEATHER_PROVIDER_UNAVAILABLE` if the provider cannot return a forecast.

### `GET /users/me/alert-preferences` - get alert preferences

- Authentication: Bearer token required. No body or query parameters.
- `200`: `{ message, error: null, preferences: Preferences }`.
- `Preferences`: `alerts: boolean`, `notifyOnImprovement: boolean`, `notifyOnWorsening: boolean`, `minUrgency: "low" | "medium" | "high" | "so_high"`.
- `401 UNAUTHORIZED`.

### `PUT /users/me/alert-preferences` - update alert preferences

- Authentication: Bearer token required. Header `Content-Type: application/json`.
- Body: required `alerts: boolean`; optional `notifyOnImprovement?: boolean` defaults to `false`; `notifyOnWorsening?: boolean` defaults to `true`; `minUrgency?: string` defaults to `medium`, with values `low|medium|high|so_high`.
- Defaults are applied when fields are omitted, so a partial PUT also resets omitted preferences to their defaults.
- `200`: `{ message, error: null, preferences: Preferences }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `PATCH /users/me/alert-preferences` - partially update alert preferences

- Authentication: Bearer token required. Header `Content-Type: application/json`.
- Body: at least one of `alerts`, `notifyOnImprovement`, `notifyOnWorsening`, or `minUrgency`. Omitted fields remain unchanged; `null` and unknown fields are rejected.
- `200`: `{ message, error: null, preferences: Preferences }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

## 5. Crops

Owners and members can read shared crops. Crop changes and member administration are generally restricted to the owner. List responses contain only the summary fields described here.

### `POST /crops` - create a crop

- Authentication: Bearer token required. `Content-Type: application/json`.
- Required body: `name: string` (1-100), `locationLatitude: number` (-90..90), `locationLongitude: number` (-180..180); optional `description?: string` (up to 500).
- `201`: `{ message, error: null, crop: { id: UUID, name: string, health: Health } }`. A new crop starts as `Healthy`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `409 ALREADY_EXISTS` if the owner already has a crop with that name.

### `GET /crops` - list accessible crops

- Authentication: Bearer token required. No body.
- Query: `page`, `limit`; optional `health` (Health), `q` (name, up to 100 characters), `sort` (field `name`, `createdAt`, or `lastUpdated`; prefix with `-` for descending). Default sort: `-lastUpdated`.
- `200`: `{ message, error: null, crops: CropSummary[], pagination }`.
- `CropSummary`: `id: UUID`, `name: string`, `health: Health`, `plantCount: number`, `role: "owner" | "member"`, `createdAt: ISODateTime`, `lastUpdated: ISODateTime`, `thumbnailUrl: string | null`. `thumbnailUrl` is the earliest uploaded crop photo, or `null` when the crop has no photos.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `GET /crops/{cropId}` - get crop details

- Authentication: Bearer token required. `cropId` is a UUID path parameter. No body or query parameters.
- `200`: `{ message, error: null, crop: CropDetail }`.
- `CropDetail`: `id: UUID`, `name: string`, `description: string | null`, `locationLatitude: number`, `locationLongitude: number`, `health: Health`, `plants: UUID[]`, `photos: Photo[]`, `users: UUID[]`, `activeAlerts: number`, `createdAt: ISODateTime`, `lastUpdated: ISODateTime`. `users` includes the owner and members.
- `400 VALIDATION_ERROR` for an invalid UUID; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `PATCH /crops/{cropId}` - update a crop

- Authentication: Bearer token and owner role required. `Content-Type: application/json`.
- Body must include at least one of: `name?: string` (1-100), `description?: string` (up to 500). Unknown fields are rejected. A `null` `description` is treated as absent, not as a request to clear it.
- `200`: envelope with `crop: CropDetail`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `409 ALREADY_EXISTS` for a duplicate crop name for the owner.

### `DELETE /crops/{cropId}` - delete a crop

- Authentication: Bearer token and owner role required. No body.
- Optional query `deletePlants=true|false`, default `false`. If `false`, plants are kept and unlinked; if `true`, they are also deleted.
- `204`: empty body.
- `400 VALIDATION_ERROR` if the query is not literally `true` or `false`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `PUT /crops/{cropId}/location` - change crop location

- Authentication: Bearer token and owner role required. `Content-Type: application/json`.
- Body: both `locationLatitude: number` (-90..90) and `locationLongitude: number` (-180..180) are required.
- `200`: `{ message, error: null, crop: { id: UUID, locationLatitude: number, locationLongitude: number } }`.
- Associated plants that still inherit the crop location are updated as well.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### Crop photos

`Photo`: `{ id: UUID, url: string, createdAt: ISODateTime }`. The same response shape is used for crop and plant photos.

### `POST /crops/{cropId}/photos` - upload crop photos

- Authentication: Bearer token and crop owner role required.
- Header: use `multipart/form-data`; let the HTTP client generate the boundary.
- Repeated form field `photos`: 1 to 5 JPEG or PNG files, maximum 5 MiB each; the total limit is 20 photos per crop.
- `201`: `{ message, error: null, photos: Photo[] }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `413 PAYLOAD_TOO_LARGE`; `422 BUSINESS_RULE_VIOLATION` when exceeding 20 photos; `502 PHOTO_STORAGE_ERROR`; `503 PHOTO_STORAGE_NOT_CONFIGURED`.

### `DELETE /crops/{cropId}/photos/{photoId}` - delete a crop photo

- Authentication: Bearer token and crop owner role required. Both IDs are UUIDs.
- `204`: empty body. The stored image is also removed from the photo provider.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `POST /crops/{cropId}/plants` - create and associate plants in bulk

- Authentication: Bearer token and owner role required. `Content-Type: application/json`.
- Body: `{ "plants": [PlantInput, ...] }`, with 1 to 50 items. Each item has:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `name` | string | Yes | 1-100 characters. |
| `type` | string | Yes | 1-50 characters. |
| `description` | string | No | Up to 500 characters. |
| `age` | integer | No | 0 to 2147483647; measured in months. |
| `speciesId` | string | No | Up to 100 characters. |
| `locationLatitude` | number | No | -90..90; must be sent together with longitude. |
| `locationLongitude` | number | No | -180..180; must be sent together with latitude. |
| `environmentRequirements` | object or null | No | See the environmental limits section. |

- If both coordinates are omitted, each plant inherits the crop's current location.
- A supplied `speciesId` must exist in the catalog. Its verified, non-null environmental limits replace the item's `environmentRequirements`; unknown IDs return `400 VALIDATION_ERROR` with a `plants[index].speciesId` detail.
- `201`: `{ message, error: null, crop: { id: UUID, name: string, plants: UUID[] }, plants: [{ id, name, type, health, cropId }] }`. `crop.plants` contains all plant IDs belonging to the crop; top-level `plants` contains only the plants created by this request, in request order.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `GET /crops/{cropId}/plants` - list plants in a crop

- Authentication: Bearer token and access to the crop required. No body.
- Query: `page`, `limit`; optional `health` (Health), `type` (string up to 50 characters). Default sort is `-lastUpdated`; the validator does not accept `sort` on this endpoint.
- `200`: `{ message, error: null, plants: CropPlant[], pagination }`.
- `CropPlant`: `id: UUID`, `name: string`, `description: string | null`, `type: string`, `age: integer | null`, `locationLatitude: number`, `locationLongitude: number`, `health: Health`, `cropId: UUID`, `speciesId: string | null`, `species: { id: string, commonName: string, scientificName: string } | null`, `thumbnailUrl: string | null` (the earliest uploaded photo), `environmentRequirements: EnvironmentRequirements | null`, `createdAt: ISODateTime`, `lastUpdated: ISODateTime`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `GET /species/search` - search the species catalog

- Authentication: Bearer token required. No body.
- Query: required `q` (2 to 100 characters); optional `page` (default 1) and `limit` (1 to 100, default 20).
- Search matches common names, aliases and scientific names without case or accent sensitivity.
- `200`: `{ message, error: null, species: [{ id, commonName, scientificName, category }], pagination }`. `category` may be `null`.
- The initial catalog contains ten approved species and curated Spanish aliases. Species data is attributed to FAO ECOCROP under CC BY 4.0; unverified requirements remain `null`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `GET /crops/{cropId}/forecast` - get a crop forecast

- Authentication: Bearer token and access to the crop required. Query is the same as `GET /users/me/forecast` (`days` or `range`, never both; defaults to 1 day).
- `200`: `{ message, error: null, forecast: Forecast }` for the crop's coordinates.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `503 WEATHER_PROVIDER_UNAVAILABLE`.

### `GET /crops/{cropId}/alerts` - get climate alerts for a crop

- Authentication: Bearer token and access to the crop required. Query `days` or `range` as for forecasts.
- Evaluates the environmental limits of each plant that has them configured. If no plants have limits, returns an empty list without querying the provider.
- `200`: `{ message, error: null, source: string | null, generatedAt: ISODateTime, days: integer, alertCount: integer, alerts: ClimateAlert[] }`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `503 WEATHER_PROVIDER_UNAVAILABLE` if a forecast is needed but unavailable.

### `POST /crops/{cropId}/users` - share a crop

- Authentication: Bearer token and owner role required. `Content-Type: application/json`.
- Required body: `{ "usernameEmail": string }`, a valid email or an alphanumeric username of 3-30 characters (maximum 255 characters).
- `201`: `{ message: string, error: null }`. No user or crop object is included.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND` if the crop or target user does not exist; `409 ALREADY_EXISTS` if the user is already a member; `422 BUSINESS_RULE_VIOLATION` if trying to add the owner.

### `DELETE /crops/{cropId}/users/{userId}` - remove a member or leave a crop

- Authentication: Bearer token required. `cropId` and `userId` are UUID path parameters. No body or query parameters.
- The owner can remove a member; a member can remove themselves. The owner cannot remove themselves.
- `204`: empty body.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND` if the crop or membership does not exist; `422 BUSINESS_RULE_VIOLATION` when trying to remove the owner.

## 6. Plants and photos

The plant creator can read a plant; members of its associated crop may also have read access. Modification and deletion require the creator or the crop owner. Attaching a plant to a crop requires ownership of that crop.
Plant and crop photo responses use the shared `Photo` shape documented in section 5.

### `POST /plants` - create a plant

- Authentication: Bearer token required. `Content-Type: application/json`.
- Body:

| Field | Type | Required | Rule |
| --- | --- | --- | --- |
| `name` | string | Yes | 1-100 characters. |
| `type` | string | Yes | 1-50 characters. |
| `locationLatitude` | number | Yes | -90..90. |
| `locationLongitude` | number | Yes | -180..180. |
| `description` | string | No | Up to 500 characters. |
| `age` | integer | No | 0 to 2147483647 months. |
| `cropId` | UUID or null | No | Optional crop; you must own it to associate the plant. `null` creates it without a crop. |
| `speciesId` | string | No | Up to 100 characters; must match a catalog entry. |
| `environmentRequirements` | object or null | No | See the environmental limits section below. |

- `201`: `{ message, error: null, plant: { id: UUID, name: string, locationLatitude: number, locationLongitude: number, environmentRequirements: EnvironmentRequirements | null, health: Health, createdAt: ISODateTime } }`.
- When `speciesId` is supplied, the server copies that species' non-null environmental limits and tracks them as species-derived. If no verified limits exist, `environmentRequirements` is `null`.
- The creation response is shorter than the detail response; do not assume it includes `type`, `description`, `photos`, or `cropId`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND` if the specified crop does not exist.

### `GET /plants` - list accessible plants

- Authentication: Bearer token required. No body.
- Query: `page`, `limit`; optional `cropId` (UUID), `type` (up to 50 characters), `health` (Health), `q` (up to 100 characters), `sort` (`name`, `age`, `createdAt`, `lastUpdated`; prefix with `-` for descending). Default: `-lastUpdated`.
- `200`: `{ message, error: null, plants: PlantSummary[], pagination }`.
- `PlantSummary`: `id: UUID`, `name: string`, `type: string`, `health: Health`, `cropId: UUID | null`, `species: { id: string, commonName: string, scientificName: string } | null`, `environmentRequirements: EnvironmentRequirements | null`, `lastUpdated: ISODateTime`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`.

### `GET /plants/{plantId}` - get plant details

- Authentication: Bearer token required. `plantId` is a UUID path parameter. No body or query parameters.
- `200`: `{ message, error: null, plant: PlantDetail }`.
- `PlantDetail`: `id: UUID`, `name: string`, `description: string | null`, `type: string`, `age: integer | null`, `locationLatitude: number`, `locationLongitude: number`, `photos: Photo[]`, `health: Health`, `cropId: UUID | null`, `speciesId: string | null`, `species: { id: string, commonName: string, scientificName: string } | null`, `environmentRequirements: EnvironmentRequirements | null`, `createdAt: ISODateTime`, `lastUpdated: ISODateTime`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `PATCH /plants/{plantId}` - update a plant

- Authentication: Bearer token and permission to modify the plant required. `Content-Type: application/json`.
- Send a partial body with at least one allowed field; unknown fields are rejected:

| Field | Type | Rule / semantics |
| --- | --- | --- |
| `name` | string | 1-100 characters. |
| `description` | string or null | Up to 500 characters. The validator treats `null` as absent; do not rely on it to clear the value. |
| `type` | string | 1-50 characters. |
| `age` | integer | 0 to 2147483647 months. |
| `locationLatitude`, `locationLongitude` | number | -90..90 and -180..180. If either is sent, both are required. |
| `cropId` | UUID or null | Associate with a crop or send `null` to unlink. Associating requires ownership of the destination crop. |
| `speciesId` | string or null | Up to 100 characters; must match a catalog entry; `null` unlinks it. |
| `health` | string | `Healthy`, `Monitoring`, `Warning`, or `Emergency`. |
| `environmentRequirements` | object or null | Replaces limits only for an unlinked plant. For a linked plant, species limits remain authoritative. |

- Manually changing the location or changing the crop disables inherited crop location.
- Linking a species copies its non-null temperature, humidity and precipitation limits. Unlinking clears these limits only when they were copied from the species; manually configured limits are preserved.
- `200`: envelope with `plant: PlantDetail`.
- `400 VALIDATION_ERROR` (including unknown `speciesId`); `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND` for the plant or destination crop.

### `DELETE /plants/{plantId}` - delete a plant

- Authentication: Bearer token and permission to modify the plant required. No body or query parameters.
- Associated photos are deleted as well.
- `204`: empty body.
- `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`.

### `GET /plants/{plantId}/alerts` - get climate alerts for a plant

- Authentication: Bearer token and read access required. Optional query: `days=1..16` or `range=day|week`; do not combine them; defaults to 1 day.
- Evaluates configured limits. If no environmental limits are configured, `alerts` is empty and no weather lookup is needed.
- `200`: same `ClimateAlertsResult` schema as `GET /crops/{cropId}/alerts`.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `503 WEATHER_PROVIDER_UNAVAILABLE` when a forecast is required.

### `GET /plants/{plantId}/care` - get species care information

- Authentication: Bearer token and read access to the plant required.
- `200`: `{ message, error: null, care: { temperatureMinC, temperatureMaxC, humidityMinPercent, humidityMaxPercent, wateringIntervalDays, sunlight, notes, source, sourceRef } }`. All fields except `source` may be `null`.
- `422 SPECIES_NOT_LINKED` if the plant has no linked species; `404 PLANT_CARE_NOT_FOUND` if the linked species has no care data. Also returns `401 UNAUTHORIZED`, `403 FORBIDDEN`, or `404 NOT_FOUND` for an inaccessible or missing plant.

### `POST /plants/{plantId}/photos` - upload photos

- Authentication: Bearer token and permission to modify the plant required.
- Header: let the HTTP client generate `Content-Type: multipart/form-data` and its boundary; do not set the boundary manually.
- Repeated form field `photos`: 1 to 5 files, each JPEG or PNG, maximum 5 MiB per file. The total limit is 20 photos per plant.
- Conceptual example: `photos=<file1>` and a second repeated `photos=<file2>` field.
- `201`: `{ message, error: null, photos: Photo[] }`.
- `400 VALIDATION_ERROR`: invalid file type/format, wrong field name, or more than 5 files; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND`; `413 PAYLOAD_TOO_LARGE` for a file larger than 5 MiB; `422 BUSINESS_RULE_VIOLATION` when exceeding the 20-photo limit; `502 PHOTO_STORAGE_ERROR`; `503 PHOTO_STORAGE_NOT_CONFIGURED` if Cloudinary is not configured.

### `DELETE /plants/{plantId}/photos/{photoId}` - delete a photo

- Authentication: Bearer token and permission to modify the plant required. Both IDs are UUIDs. No body or query parameters.
- `204`: empty body.
- `400 VALIDATION_ERROR`; `401 UNAUTHORIZED`; `403 FORBIDDEN`; `404 NOT_FOUND` if the plant or photo cannot be found.

## 7. Shared weather schemas

### `Forecast`

```json
{
  "location": { "latitude": -17.39, "longitude": -66.15 },
  "source": "Open-Meteo",
  "fetchedAt": "2026-12-05T12:30:00.000Z",
  "days": 1,
  "daily": [
    {
      "date": "2026-12-05",
      "tempMin": 12.4,
      "tempMax": 24.1,
      "precipitationMm": 0.2,
      "precipitationProbability": 10,
      "humidity": 58
    }
  ]
}
```

- `location.latitude` and `location.longitude`: numbers.
- `source`: string identifying the provider. When displaying this data, the client must show the attribution and link to Open-Meteo (`https://open-meteo.com`).
- `fetchedAt`: ISODateTime; `days`: integer from 1 to 16.
- Each `daily` item has `date: YYYY-MM-DD`, `tempMin: number | null`, `tempMax: number | null`, `precipitationMm: number | null`, `precipitationProbability: integer | null`, `humidity: integer | null`.

### `ClimateAlert` and `ClimateAlertsResult`

`ClimateAlert`: `id: string`, `plantId: UUID`, `plantName: string`, `date: YYYY-MM-DD`, `metric: "tempMin" | "tempMax" | "humidity" | "precipitationMm"`, `condition: "below_minimum" | "above_maximum"`, `observed: number`, `limit: number`, `unit: string` (`C`, `%`, or `mm`), `severity: "warning"`, `message: string`.

`ClimateAlertsResult`: `source: string | null`, `generatedAt: ISODateTime`, `days: integer`, `alertCount: integer`, `alerts: ClimateAlert[]`. The endpoint adds the `{ message, error: null, ... }` envelope. Alerts compare forecasts with configured limits; they are not official severe-weather alerts or irrigation recommendations.

## 8. Plant environmental limits

`environmentRequirements` accepts any non-empty subset of these numeric fields:

| Field | Unit | Range |
| --- | --- | --- |
| `temperatureMinC`, `temperatureMaxC` | degrees Celsius | -100 to 70 |
| `humidityMinPercent`, `humidityMaxPercent` | percent | 0 to 100 |
| `precipitationMinMm`, `precipitationMaxMm` | daily millimeters | 0 to 1000 |

If both minimum and maximum are provided for a metric, the minimum must be less than or equal to the maximum. Additional properties are not accepted. `null` is accepted on create/update for unlinked plants and removes their limits. When a species is linked, its verified non-null limits are authoritative and the service records whether requirements were copied from the catalog. Unlinking removes species-derived limits but preserves requirements not sourced from the species. `precipitationMinMm` only compares daily precipitation and is not an irrigation recommendation.

## 9. Error catalog

| HTTP | `error.code` | Meaning and expected handling |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | Invalid body, query, UUID, file type, or input format. `details` usually describes `field` and `issue`. Also used for malformed JSON. |
| 401 | `UNAUTHORIZED` | JWT missing, malformed, expired, or associated user no longer exists. |
| 401 | `INVALID_CREDENTIALS` | Incorrect login credentials or incorrect current password during password change. |
| 403 | `FORBIDDEN` | Authenticated user lacks permission for the crop, plant, or operation. |
| 404 | `NOT_FOUND` | Resource not found or route not found (`Resource not found`). Plant care may return `PLANT_CARE_NOT_FOUND` when the linked species has no care data. |
| 409 | `ALREADY_EXISTS` | Username/email conflict, duplicate crop, or user already shared with a crop, depending on endpoint. |
| 413 | `PAYLOAD_TOO_LARGE` | JSON body larger than 100 KB or photo larger than 5 MiB. |
| 422 | `BUSINESS_RULE_VIOLATION` | Domain rule violation, such as sharing with the owner, removing the owner, reusing the current password, or exceeding the per-plant photo limit. `SPECIES_NOT_LINKED` is returned by plant care when a plant has no catalog species. |
| 429 | `RATE_LIMITED` | Too many failed login attempts. |
| 502 | `PHOTO_STORAGE_ERROR` | Failure while storing photos with the external provider. |
| 503 | `WEATHER_PROVIDER_UNAVAILABLE` | Forecast unavailable. |
| 503 | `PHOTO_STORAGE_NOT_CONFIGURED` | Cloudinary is not configured; only photo uploads are affected. |
| 500 | `INTERNAL_ERROR` | Unexpected failure. The message is generic; clients may offer a limited retry but must not assume the operation did not complete. |

Generic infrastructure or validation errors may omit `details`. For a JSON body that is too large, the response body is `{ "message": "Request body too large", "error": { "code": "VALIDATION_ERROR" } }`. Malformed JSON uses a similar body with `message: "Malformed JSON body"`.

## 10. Documentation routes

These routes are outside `/api/v1`:

- `GET /api-docs`: Swagger UI.
- `GET /api-docs.json`: OpenAPI specification as JSON.

## 11. Notes for agents implementing clients

1. Implement a decoder that preserves `null`, handles `204` without a body, and extracts errors using `status` plus `error.code`.
2. Do not assume create, summary, and detail response schemas are identical; each operation's fields are listed separately.
3. Send coordinates and ages as JSON numbers, booleans as JSON booleans, and UUIDs as strings. Query values are sent as URL strings.
4. Use `sort=-field` for descending order. The `field:DESC` format shown in the Swagger example does not match the runtime validator.
5. Use `PATCH` for partial updates; do not send unknown fields. For preferences, `PUT` applies defaults to omitted optional fields.
6. For multipart uploads, let the HTTP library generate the `Content-Type` and boundary.
7. Forecasts use Open-Meteo; display the source and attribution link when presenting forecast data.

## 12. Contract sources of truth

This guide was checked against the service routes, validators, controllers, presenters, and middleware. If the contract changes, update this guide together with `src/docs/swaggerSpec.js`. The main implementation areas are `src/routes/`, `src/validators/`, `src/controllers/`, `src/presenters/`, `src/middlewares/`, and `src/services/`.
