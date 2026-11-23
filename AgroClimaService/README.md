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

4. Run the database migrations (Sequelize and Umzug).

```bash
npm run migrate
```

To revert the last applied migration:

```bash
npm run migrate:undo
```

5. Start the server.

```bash
npm run dev
npm start
```

The API is served under `http://localhost:3000/api/v1`.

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