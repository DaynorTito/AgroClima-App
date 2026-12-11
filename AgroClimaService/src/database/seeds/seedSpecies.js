import { sequelize } from '../../config/database.js';
import { Species } from '../../models/speciesModel.js';
import { initialSpecies } from './initialSpecies.js';

const seed = async () => {
  await sequelize.authenticate();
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

seed()
  .catch((error) => {
    console.error(`Species seed failed: ${error.message}`);
    process.exitCode = 1;
  })
  .finally(() => sequelize.close());
