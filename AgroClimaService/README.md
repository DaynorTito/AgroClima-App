# AgroClima Service

REST API for AgroClima. This release contains the Users module: registration, authentication, profile, password, location, weather forecast and alert preferences.

## Requirements

- Node.js 20 or later
- MySQL 8.0.16 or later

## Setup

1. Install dependencies.

```bash
npm install
```

2. Create the database and a dedicated user.

```sql
CREATE DATABASE agroclima CHARACTER SET utf8mb4;
CREATE USER 'agroclima'@'%' IDENTIFIED BY 'change_me';
GRANT ALL PRIVILEGES ON agroclima.* TO 'agroclima'@'%';
FLUSH PRIVILEGES;
```

3. Create the environment file and edit the values.

```bash
cp .env.example .env
```

`JWT_SECRET` must have at least 32 characters. A random value can be generated with:

```bash
node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"
```

4. Start the server. By default, Sequelize creates or updates the schema from the models when the service starts.

```bash
npm run dev
```

Migrations are optional and can still be run manually when needed:

```bash
npm run migrate
npm run migrate:undo
```

Set `AUTO_MIGRATE=true` to run pending migrations on startup. Set `AUTO_SYNC=false` to disable model synchronization, or `AUTO_SYNC_ALTER=false` to create missing tables without changing existing columns. `AUTO_SYNC_ALTER=true` is enabled by default so model changes to columns and relationships are applied automatically; back up production data before enabling schema alterations.

```bash
npm run dev
npm start
```

The API is served under `http://localhost:3000/api/v1`.
Swagger UI is available at `http://localhost:3000/api-docs`.
The OpenAPI JSON document is available at `http://localhost:3000/api-docs.json`.

## Endpoints

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| POST | /users | No | Create a user |
| POST | /auth/login | No | Log in and obtain a token |
| GET | /users/me | Yes | Get my profile |
| PATCH | /users/me | Yes | Update my profile |
| PUT | /users/me/password | Yes | Change my password |
| PUT | /users/me/location | Yes | Change my location |
| GET | /users/me/forecast | Yes | Forecast for my location (`range=day|week`) |
| GET | /users/me/alert-preferences | Yes | Get notification preferences |
| PUT | /users/me/alert-preferences | Yes | Update notification preferences |
| DELETE | /users/me | Yes | Delete my account |

Forecast endpoints accept `?days=1` through `?days=16`. The existing `?range=day` and `?range=week` forms remain supported; send only one of `days` or `range`.




## Database schema and migrations

The Sequelize models are the default source of truth for the database schema. On startup, `sequelize.sync({ alter: true })` maps model column types, sizes, and declared relationships into MySQL. Migrations under `src/database/migrations/` remain available but are not run automatically unless `AUTO_MIGRATE=true` is set. To apply or revert them manually:

```bash
npm run migrate
npm run migrate:undo
```

## Plant photos (optional)

Photos are optional: a plant never requires them. To enable uploads, create a Cloudinary account and set these variables in `.env`:

```
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
```

Without them, the photo endpoints respond `503 PHOTO_STORAGE_NOT_CONFIGURED` and everything else keeps working. Limits: JPEG or PNG, 5 MB per file, 5 files per request, 20 photos per plant.

## Plant endpoints

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| POST | /plants | Yes | Create a plant |
| GET | /plants | Yes | List my plants (filters: cropId, type, health, q, sort, page, limit) |
| GET | /plants/{plantId} | Yes | Get a plant |
| PATCH | /plants/{plantId} | Yes | Update a plant |
| DELETE | /plants/{plantId} | Yes | Delete a plant and its photos |
| POST | /plants/{plantId}/photos | Yes | Upload photos (multipart, field `photos`) |
| DELETE | /plants/{plantId}/photos/{photoId} | Yes | Delete a photo |
| GET | /plants/{plantId}/alerts | Yes | Evaluate forecast against this plant's configured environmental limits |

Environmental limits are optional and can be set on plant creation or update. For example:

```json
{
  "environmentRequirements": {
    "temperatureMinC": 8,
    "temperatureMaxC": 32,
    "humidityMinPercent": 35,
    "humidityMaxPercent": 85,
    "precipitationMinMm": 1,
    "precipitationMaxMm": 25
  }
}
```

The supported limits are `temperatureMinC`, `temperatureMaxC`, `humidityMinPercent`, `humidityMaxPercent`, `precipitationMinMm` and `precipitationMaxMm`. Alerts are calculated from the latest Open-Meteo forecast when requested; plants without configured limits produce no alerts. `GET /crops/{cropId}/alerts` evaluates all plants in a crop. These are forecast warnings, not official severe-weather alerts or irrigation recommendations.

```bash
curl -X POST http://localhost:3000/api/v1/plants \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Small sequoia one","type":"Herbal","age":2,"locationLatitude":-17.3935,"locationLongitude":-66.157}'

curl -X POST http://localhost:3000/api/v1/plants/<plantId>/photos \
  -H "Authorization: Bearer <token>" \
  -F "photos=@./leaf.jpg" -F "photos=@./plant.png"
```

## Quick check

```bash
curl -X POST http://localhost:3000/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Jhon","lastName":"Alvarez","usernameEmail":"jhon@gmail.com","password":"A@dmin123","locationLatitude":-17.3935,"locationLongitude":-66.157,"city":"Cochabamba","country":"Bolivia"}'

curl -X POST http://localhost:3000/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usernameEmail":"jhon@gmail.com","password":"A@dmin123"}'

curl http://localhost:3000/api/v1/users/me/forecast?range=week \
  -H "Authorization: Bearer <token>"
```

## Weather data attribution

Forecasts are provided by Open-Meteo (CC BY 4.0). Client applications must display the `source` field of the forecast response and link to https://open-meteo.com. The free tier is intended for non-commercial use.

## Notes

- Behind a reverse proxy, configure Express `trust proxy` so the login rate limiter sees the real client address.
- Forecast data is cached in memory per process. Use a shared cache if the service runs with several instances.
- Applied migrations are tracked in the `SequelizeMeta` table.