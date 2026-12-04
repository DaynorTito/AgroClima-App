import test from 'node:test';
import assert from 'node:assert/strict';
import { createClimateAlertService, evaluateClimateAlerts } from '../src/services/climateAlertService.js';
import { readEnvironmentRequirements } from '../src/validators/environmentRequirements.js';
import { validateForecastQuery } from '../src/validators/userValidator.js';

const plant = {
  id: 'plant-1',
  name: 'Tomato',
  locationLatitude: -17.3935,
  locationLongitude: -66.157,
  environmentRequirements: { temperatureMinC: 8, humidityMaxPercent: 75 },
};

test('supports legacy forecast ranges and Open-Meteo day limits', () => {
  assert.deepEqual(validateForecastQuery({ range: 'day' }), { days: 1 });
  assert.deepEqual(validateForecastQuery({ range: 'week' }), { days: 7 });
  assert.deepEqual(validateForecastQuery({ days: '16' }), { days: 16 });
  assert.throws(() => validateForecastQuery({ days: '17' }));
  assert.throws(() => validateForecastQuery({ days: '2', range: 'week' }));
});

test('validates environmental limits and ordered ranges', () => {
  const issues = [];
  const value = readEnvironmentRequirements(
    { temperatureMinC: 5, temperatureMaxC: 30, humidityMaxPercent: 90 },
    issues,
  );
  assert.deepEqual(value, { temperatureMinC: 5, temperatureMaxC: 30, humidityMaxPercent: 90 });
  assert.deepEqual(issues, []);

  const invalid = [];
  readEnvironmentRequirements({ temperatureMinC: 35, temperatureMaxC: 20 }, invalid);
  assert.equal(invalid.length, 1);
});

test('creates warnings only when forecast values exceed configured limits', () => {
  const alerts = evaluateClimateAlerts(plant, [
    { date: '2026-12-03', tempMin: 5, tempMax: 22, humidity: 80, precipitationMm: 4 },
    { date: '2026-12-04', tempMin: 9, tempMax: 24, humidity: 60, precipitationMm: 4 },
  ]);
  assert.equal(alerts.length, 2);
  assert.deepEqual(alerts.map(({ metric, condition }) => [metric, condition]), [
    ['tempMin', 'below_minimum'],
    ['humidity', 'above_maximum'],
  ]);
});

test('shares one forecast request across plants at the same coordinates', async () => {
  let requests = 0;
  const service = createClimateAlertService({
    forecastService: {
      async getForecast({ days }) {
        requests += 1;
        return {
          source: 'Open-Meteo',
          daily: Array.from({ length: days }, (_, index) => ({
            date: `2026-12-${String(index + 3).padStart(2, '0')}`,
            tempMin: 5,
            tempMax: 20,
            humidity: 60,
            precipitationMm: 2,
          })),
        };
      },
    },
  });
  const result = await service.getAlertsForPlants([plant, { ...plant, id: 'plant-2' }], 7);
  assert.equal(requests, 1);
  assert.equal(result.days, 7);
  assert.equal(result.alertCount, 14);
  assert.equal(result.source, 'Open-Meteo');
});

test('returns no alerts without fetching weather when no limits are configured', async () => {
  const service = createClimateAlertService({
    forecastService: { async getForecast() { throw new Error('must not fetch'); } },
  });
  const result = await service.getAlertsForPlants([{ ...plant, environmentRequirements: null }], 7);
  assert.equal(result.alertCount, 0);
  assert.deepEqual(result.alerts, []);
});
