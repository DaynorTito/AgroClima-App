import test from 'node:test';
import assert from 'node:assert/strict';
import { up as normalizeUnknownSpeciesIds } from '../src/database/migrations/006_null_unknown_species_ids.js';
import { up as createCropPhotos } from '../src/database/migrations/007_create_crop_photos.js';
import { up as alignSpeciesCollations } from '../src/database/migrations/008_align_species_id_collations.js';

test('legacy species cleanup compares identifiers without relying on column collations', async () => {
  let statement;
  await normalizeUnknownSpeciesIds({
    sequelize: {
      async query(sql) {
        statement = sql;
        return [{ count: 0 }];
      },
    },
  });

  assert.match(statement, /BINARY species\.id = BINARY plant\.species_id/);
});

test('crop photo migration adopts a table already created by model synchronization', async () => {
  let createdTable = false;
  let addedIndex = false;
  await createCropPhotos({
    async showAllTables() {
      return ['crop_photos'];
    },
    async showIndex() {
      return [{ name: 'idx_crop_photos_crop_id' }];
    },
    async createTable() {
      createdTable = true;
    },
    async addIndex() {
      addedIndex = true;
    },
  });

  assert.equal(createdTable, false);
  assert.equal(addedIndex, false);
});

test('species collation migration aligns both sides of the plant association', async () => {
  const statements = [];
  const columns = {
    plants: [{ Field: 'species_id', Collation: 'utf8mb4_0900_ai_ci' }],
    species: [{ Field: 'id', Collation: 'utf8mb4_general_ci' }],
  };
  await alignSpeciesCollations({
    sequelize: {
      async query(sql) {
        if (sql.startsWith('SHOW FULL COLUMNS FROM')) {
          return [columns[sql.endsWith('plants') ? 'plants' : 'species']];
        }
        statements.push(sql);
      },
    },
  });

  assert.equal(statements.length, 2);
  assert.match(statements[0], /ALTER TABLE plants MODIFY species_id/);
  assert.match(statements[1], /ALTER TABLE species MODIFY id/);
  assert.ok(statements.every((sql) => sql.includes('COLLATE utf8mb4_unicode_ci')));
});

test('species collation migration avoids altering already aligned columns', async () => {
  const statements = [];
  await alignSpeciesCollations({
    sequelize: {
      async query(sql) {
        if (sql.startsWith('SHOW FULL COLUMNS FROM')) {
          const field = sql.endsWith('plants') ? 'species_id' : 'id';
          return [[{ Field: field, Collation: 'utf8mb4_unicode_ci' }]];
        }
        statements.push(sql);
      },
    },
  });

  assert.deepEqual(statements, []);
});
