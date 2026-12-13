import { QueryTypes } from 'sequelize';

export const up = async (queryInterface) => {
  const [result] = await queryInterface.sequelize.query(
    `SELECT COUNT(*) AS count
     FROM plants AS plant
     LEFT JOIN species ON BINARY species.id = BINARY plant.species_id
     WHERE plant.species_id IS NOT NULL AND species.id IS NULL`,
    { type: QueryTypes.SELECT },
  );
  const orphanCount = Number(result.count);

  if (orphanCount > 0 && process.env.CONFIRM_ORPHAN_SPECIES_ID_CLEANUP !== 'true') {
    throw new Error(
      `${orphanCount} plants reference unknown species IDs. Review the data, then set CONFIRM_ORPHAN_SPECIES_ID_CLEANUP=true to null those IDs.`,
    );
  }

  if (orphanCount > 0) {
    await queryInterface.sequelize.query(
      `UPDATE plants AS plant
       LEFT JOIN species ON BINARY species.id = BINARY plant.species_id
       SET plant.species_id = NULL
       WHERE plant.species_id IS NOT NULL AND species.id IS NULL`,
    );
  }
};

export const down = async () => {};
