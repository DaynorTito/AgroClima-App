import { sequelize } from '../config/database.js';
import { seedSpeciesCatalog } from './seeders/speciesCatalog.js';

const seed = async () => {
  await sequelize.authenticate();
  await seedSpeciesCatalog(sequelize.getQueryInterface());
};

seed()
  .catch((error) => {
    console.error(`Species seed failed: ${error.message}`);
    process.exitCode = 1;
  })
  .finally(() => sequelize.close());
