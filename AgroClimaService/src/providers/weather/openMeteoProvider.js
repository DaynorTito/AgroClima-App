const BASE_URL = 'https://api.open-meteo.com/v1/forecast';

const DAILY_VARIABLES = [
  'temperature_2m_min',
  'temperature_2m_max',
  'precipitation_sum',
  'precipitation_probability_max',
  'relative_humidity_2m_mean',
].join(',');

const toRoundedInteger = (value) => (typeof value === 'number' ? Math.round(value) : null);

export const createOpenMeteoProvider = ({ timeoutMs }) => ({
  name: 'Open-Meteo',

  async getDailyForecast({ latitude, longitude, days }) {
    const params = new URLSearchParams({
      latitude: String(latitude),
      longitude: String(longitude),
      daily: DAILY_VARIABLES,
      timezone: 'auto',
      forecast_days: String(days),
    });

    const response = await fetch(`${BASE_URL}?${params}`, {
      signal: AbortSignal.timeout(timeoutMs),
    });
    if (!response.ok) {
      throw new Error(`Open-Meteo responded with status ${response.status}`);
    }

    const { daily } = await response.json();
    if (!daily?.time) {
      throw new Error('Open-Meteo returned an unexpected payload');
    }

    return daily.time.map((date, index) => ({
      date,
      tempMin: daily.temperature_2m_min[index],
      tempMax: daily.temperature_2m_max[index],
      precipitationMm: daily.precipitation_sum[index],
      precipitationProbability: toRoundedInteger(daily.precipitation_probability_max[index]),
      humidity: toRoundedInteger(daily.relative_humidity_2m_mean[index]),
    }));
  },
});
