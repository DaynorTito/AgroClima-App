const SPECIES_ID_COLLATION = 'utf8mb4_unicode_ci';

export const up = async (queryInterface) => {
  const [plantColumns] = await queryInterface.sequelize.query(
    'SHOW FULL COLUMNS FROM plants',
  );
  const [speciesColumns] = await queryInterface.sequelize.query(
    'SHOW FULL COLUMNS FROM species',
  );
  const plantSpeciesId = plantColumns.find(({ Field }) => Field === 'species_id');
  const speciesId = speciesColumns.find(({ Field }) => Field === 'id');

  if (!plantSpeciesId || !speciesId) {
    throw new Error('Expected plants.species_id and species.id columns before aligning collations.');
  }

  if (plantSpeciesId.Collation !== SPECIES_ID_COLLATION) {
    await queryInterface.sequelize.query(
      `ALTER TABLE plants MODIFY species_id VARCHAR(100) CHARACTER SET utf8mb4 COLLATE ${SPECIES_ID_COLLATION} NULL`,
    );
  }
  if (speciesId.Collation !== SPECIES_ID_COLLATION) {
    await queryInterface.sequelize.query(
      `ALTER TABLE species MODIFY id VARCHAR(100) CHARACTER SET utf8mb4 COLLATE ${SPECIES_ID_COLLATION} NOT NULL`,
    );
  }
};

export const down = async () => {};
