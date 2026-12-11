export const toSpeciesSummary = (species) => ({
  id: species.id,
  commonName: species.commonName,
  scientificName: species.scientificName,
  category: species.category,
});

export const toSpeciesCare = (species) => ({
  temperatureMinC: species.temperatureMinC,
  temperatureMaxC: species.temperatureMaxC,
  humidityMinPercent: species.humidityMinPercent,
  humidityMaxPercent: species.humidityMaxPercent,
  wateringIntervalDays: species.wateringIntervalDays,
  sunlight: species.sunlight,
  notes: species.notes,
  source: species.source,
  sourceRef: species.sourceRef,
});
