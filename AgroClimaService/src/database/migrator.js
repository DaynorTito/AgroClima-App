import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { Umzug, SequelizeStorage } from 'umzug';
import { sequelize } from '../config/database.js';

const currentDir = path.dirname(fileURLToPath(import.meta.url));

export const umzug = new Umzug({
  migrations: {
    glob: ['migrations/*.js', { cwd: currentDir }],
    resolve: ({ name, path: filePath, context }) => ({
      name,
      up: async () => (await import(pathToFileURL(filePath).href)).up(context),
      down: async () => (await import(pathToFileURL(filePath).href)).down(context),
    }),
  },
  context: sequelize.getQueryInterface(),
  storage: new SequelizeStorage({ sequelize }),
  logger: console,
});

export const runPendingMigrations = () => umzug.up();
