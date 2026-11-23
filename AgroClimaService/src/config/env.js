import 'dotenv/config';

const required = (name) => {
  const value = process.env[name];
  if (!value) {
    throw new Error(`Missing environment variable: ${name}`);
  }
  return value;
};

const jwtSecret = required('JWT_SECRET');
if (jwtSecret.length < 32) {
  throw new Error('JWT_SECRET must have at least 32 characters');
}

export const env = {
  port: Number(process.env.PORT ?? 3000),
  nodeEnv: process.env.NODE_ENV ?? 'development',
  db: {
    host: required('DB_HOST'),
    port: Number(process.env.DB_PORT ?? 3306),
    user: required('DB_USER'),
    password: process.env.DB_PASSWORD ?? '',
    database: required('DB_NAME'),
  },
  jwt: {
    secret: jwtSecret,
    expiresIn: process.env.JWT_EXPIRES_IN ?? '1h',
  },
  weather: {
    timeoutMs: Number(process.env.WEATHER_TIMEOUT_MS ?? 5000),
    cacheTtlSeconds: Number(process.env.WEATHER_CACHE_TTL_SECONDS ?? 1800),
  },
  loginRateLimit: {
    windowMs: Number(process.env.LOGIN_RATE_LIMIT_WINDOW_MINUTES ?? 15) * 60 * 1000,
    max: Number(process.env.LOGIN_RATE_LIMIT_MAX ?? 10),
  },
};
