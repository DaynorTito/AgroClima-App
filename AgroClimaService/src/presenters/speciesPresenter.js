export const toSpeciesSearchResult = (species) => ({
  id: species.id,
  commonName: species.commonName,
  scientificName: species.scientificName,
  category: species.category,
});

export const toLinkedSpecies = (species) =>
  species
    ? {
        id: species.id,
        commonName: species.commonName,
        scientificName: species.scientificName,
      }
    : null;

export const toPlantCare = (species) => ({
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
