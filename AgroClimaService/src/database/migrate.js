import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { Umzug, SequelizeStorage } from 'umzug';
import { sequelize } from '../config/database.js';

const currentDir = path.dirname(fileURLToPath(import.meta.url));

const umzug = new Umzug({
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

const run = async () => {
  const command = process.argv[2] ?? 'up';

  if (command === 'up') {
    await umzug.up();
  } else if (command === 'down') {
    await umzug.down();
  } else {
    throw new Error(`Unknown command: ${command}`);
  }

  console.log('Migrations finished');
};

run()
  .catch((error) => {
    console.error(`Migration failed: ${error.message}`);
    process.exitCode = 1;
  })
  .finally(() => sequelize.close());
  