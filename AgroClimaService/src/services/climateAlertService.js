const checks = [
  { requirement: 'temperatureMinC', metric: 'tempMin', condition: 'below_minimum', label: 'Minimum temperature', unit: 'C' },
  { requirement: 'temperatureMaxC', metric: 'tempMax', condition: 'above_maximum', label: 'Maximum temperature', unit: 'C' },
  { requirement: 'humidityMinPercent', metric: 'humidity', condition: 'below_minimum', label: 'Relative humidity', unit: '%' },
  { requirement: 'humidityMaxPercent', metric: 'humidity', condition: 'above_maximum', label: 'Relative humidity', unit: '%' },
  { requirement: 'precipitationMinMm', metric: 'precipitationMm', condition: 'below_minimum', label: 'Daily precipitation', unit: 'mm' },
  { requirement: 'precipitationMaxMm', metric: 'precipitationMm', condition: 'above_maximum', label: 'Daily precipitation', unit: 'mm' },
];

const coordinateKey = (plant) =>
  `${Number(plant.locationLatitude).toFixed(6)}:${Number(plant.locationLongitude).toFixed(6)}`;

export const evaluateClimateAlerts = (plant, daily) => {
  const requirements = plant.environmentRequirements;
  if (!requirements) {
    return [];
  }

  const alerts = [];
  for (const forecastDay of daily) {
    for (const check of checks) {
      const limit = requirements[check.requirement];
      const observed = forecastDay[check.metric];
      if (limit === undefined || typeof observed !== 'number' || !Number.isFinite(observed)) {
        continue;
      }

      const outsideRange = check.condition === 'below_minimum' ? observed < limit : observed > limit;
      if (!outsideRange) {
        continue;
      }

      alerts.push({
        id: `${plant.id}:${forecastDay.date}:${check.requirement}`,
        plantId: plant.id,
        plantName: plant.name,
        date: forecastDay.date,
        metric: check.metric,
        condition: check.condition,
        observed,
        limit,
        unit: check.unit,
        severity: 'warning',
        message: `${check.label} forecast (${observed} ${check.unit}) is ${check.condition === 'below_minimum' ? 'below' : 'above'} the configured plant limit (${limit} ${check.unit}).`,
      });
    }
  }
  return alerts;
};

export const createClimateAlertService = ({ forecastService }) => ({
  async getAlertsForPlants(plants, days) {
    const configuredPlants = plants.filter((plant) => plant.environmentRequirements);
    if (configuredPlants.length === 0) {
      return {
        source: null,
        generatedAt: new Date().toISOString(),
        days,
        alertCount: 0,
        alerts: [],
      };
    }

    const locations = new Map();
    for (const plant of configuredPlants) {
      const key = coordinateKey(plant);
      if (!locations.has(key)) {
        locations.set(key, {
          latitude: Number(plant.locationLatitude),
          longitude: Number(plant.locationLongitude),
          plants: [],
        });
      }
      locations.get(key).plants.push(plant);
    }

    const forecasts = await Promise.all(
      [...locations.values()].map(async ({ latitude, longitude, plants: locationPlants }) => {
        const forecast = await forecastService.getForecast({ latitude, longitude, days });
        return {
          source: forecast.source,
          alerts: locationPlants.flatMap((plant) => evaluateClimateAlerts(plant, forecast.daily)),
        };
      }),
    );
    const alerts = forecasts.flatMap((forecast) => forecast.alerts);

    return {
      source: forecasts.every((forecast) => forecast.source === forecasts[0].source)
        ? forecasts[0].source
        : 'Multiple weather sources',
      generatedAt: new Date().toISOString(),
      days,
      alertCount: alerts.length,
      alerts,
    };
  },
});
