import { Species } from '../../models/speciesModel.js';
import { initialSpecies } from '../seeds/initialSpecies.js';

export const up = async () => {
  await Species.bulkCreate(initialSpecies, {
    updateOnDuplicate: [
      'commonName',
      'scientificName',
      'category',
      'aliases',
      'temperatureMinC',
      'temperatureMaxC',
      'humidityMinPercent',
      'humidityMaxPercent',
      'precipitationMinMm',
      'precipitationMaxMm',
      'wateringIntervalDays',
      'sunlight',
      'notes',
      'source',
      'sourceRef',
      'license',
    ],
  });
};

export const down = async () => {
  await Species.destroy({
    where: {
      id: initialSpecies.map((species) => species.id),
    },
  });
};
