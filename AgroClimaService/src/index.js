import { env } from './config/env.js';
import { sequelize } from './config/database.js';
import { createApp } from './app.js';

const start = async () => {
  await sequelize.authenticate();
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
