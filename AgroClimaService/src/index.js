import { env } from './config/env.js';
import { sequelize } from './config/database.js';
import { runPendingMigrations } from './database/migrator.js';
import { up as alignSpeciesIdCollations } from './database/migrations/008_align_species_id_collations.js';
import { seedSpeciesCatalog } from './database/seeders/speciesCatalog.js';
import { createApp } from './app.js';

const start = async () => {
  await sequelize.authenticate();

  if (env.autoMigrate) {
    await runPendingMigrations();
  }
  if (env.autoSync) {
    await sequelize.sync({ alter: env.autoSyncAlter });
  }
  await alignSpeciesIdCollations(sequelize.getQueryInterface());
  await seedSpeciesCatalog(sequelize.getQueryInterface());

  if (![env.cloudinary.cloudName, env.cloudinary.apiKey, env.cloudinary.apiSecret].every(Boolean)) {
    console.warn(
      'Cloudinary photo storage is not configured; photo uploads will return 503 PHOTO_STORAGE_NOT_CONFIGURED.',
    );
  }

  const app = createApp();
  const server = app.listen(env.port, () => {
    console.log(`AgroClima service listening on port ${env.port}`);
  });

  const shutdown = (signal) => {
    console.log(`Received ${signal}, shutting down`);
    server.close(async () => {
      await sequelize.close();
      process.exit(0);
    });
  };

  process.on('SIGINT', () => shutdown('SIGINT'));
  process.on('SIGTERM', () => shutdown('SIGTERM'));
};

start().catch((error) => {
  console.error(`Startup failed: ${error.message}`);
  process.exit(1);
});
