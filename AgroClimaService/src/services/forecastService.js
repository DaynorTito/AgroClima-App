import { AppError } from '../errors/AppError.js';

const RANGE_DAYS = { day: 1, week: 7 };

const buildCacheKey = (latitude, longitude, days) =>
  `${latitude.toFixed(2)}:${longitude.toFixed(2)}:${days}`;

const toForecast = (entry, latitude, longitude) => ({
  location: { latitude, longitude },
  source: entry.source,
  fetchedAt: entry.fetchedAt,
  days: entry.daily.length,
  daily: entry.daily,
});

export const createForecastService = ({ providers, cache, cacheTtlMs }) => ({
  async getForecast({ latitude, longitude, range, days: requestedDays }) {
    const days = requestedDays ?? RANGE_DAYS[range];
    const key = buildCacheKey(latitude, longitude, days);
    const cached = cache.get(key);

    if (cached?.fresh) {
      return toForecast(cached.value, latitude, longitude);
    }

    for (const provider of providers) {
      try {
        const daily = await provider.getDailyForecast({ latitude, longitude, days });
        const entry = {
          source: provider.name,
          fetchedAt: new Date().toISOString(),
          daily,
        };
        cache.set(key, entry, cacheTtlMs);
        return toForecast(entry, latitude, longitude);
      } catch (error) {
        console.error(`Weather provider ${provider.name} failed: ${error.message}`);
      }
    }

    if (cached) {
      return toForecast(cached.value, latitude, longitude);
    }

    throw new AppError(503, 'WEATHER_PROVIDER_UNAVAILABLE', 'Weather provider unavailable');
  },
});
