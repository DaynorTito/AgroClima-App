import { sequelize } from '../config/database.js';
import { umzug } from './migrator.js';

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
  