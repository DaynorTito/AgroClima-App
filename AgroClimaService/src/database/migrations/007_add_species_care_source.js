import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  const columns = await queryInterface.describeTable('plants');
  if (!columns.environment_requirements_source) {
    await queryInterface.addColumn(
      'plants',
      'environment_requirements_source',
      {
        type: DataTypes.STRING(20),
        allowNull: true,
      },
    );
  }

  await queryInterface.sequelize.query(`
    UPDATE plants
    SET species_id = NULL
    WHERE species_id IS NOT NULL
      AND NOT EXISTS (
        SELECT 1 FROM species WHERE species.id = plants.species_id
      )
  `);
};

export const down = async (queryInterface) => {
  const columns = await queryInterface.describeTable('plants');
  if (columns.environment_requirements_source) {
    await queryInterface.removeColumn('plants', 'environment_requirements_source');
  }
};
