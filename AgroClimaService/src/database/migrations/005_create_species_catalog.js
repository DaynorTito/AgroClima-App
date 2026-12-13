import { DataTypes } from 'sequelize';
import { seedSpeciesCatalog } from '../seeders/speciesCatalog.js';

export const up = async (queryInterface) => {
  const tables = await queryInterface.showAllTables();
  if (!tables.some((table) => String(table).toLowerCase() === 'species')) {
    await queryInterface.createTable(
      'species',
      {
        id: { type: DataTypes.STRING(100), primaryKey: true, allowNull: false },
        common_name: { type: DataTypes.STRING(100), allowNull: false },
        scientific_name: { type: DataTypes.STRING(150), allowNull: false },
        category: { type: DataTypes.STRING(100), allowNull: true },
        aliases: { type: DataTypes.JSON, allowNull: false },
        temperature_min_c: { type: DataTypes.FLOAT, allowNull: true },
        temperature_max_c: { type: DataTypes.FLOAT, allowNull: true },
        humidity_min_percent: { type: DataTypes.FLOAT, allowNull: true },
        humidity_max_percent: { type: DataTypes.FLOAT, allowNull: true },
        precipitation_min_mm: { type: DataTypes.FLOAT, allowNull: true },
        precipitation_max_mm: { type: DataTypes.FLOAT, allowNull: true },
        watering_interval_days: { type: DataTypes.INTEGER, allowNull: true },
        sunlight: { type: DataTypes.TEXT, allowNull: true },
        notes: { type: DataTypes.TEXT, allowNull: true },
        source: { type: DataTypes.STRING(255), allowNull: false },
        source_ref: { type: DataTypes.STRING(1000), allowNull: true },
        license: { type: DataTypes.STRING(100), allowNull: false },
        created_at: { type: DataTypes.DATE(3), allowNull: false },
        updated_at: { type: DataTypes.DATE(3), allowNull: false },
      },
      { charset: 'utf8mb4' },
    );
  }

  const plantColumns = await queryInterface.describeTable('plants');
  if (!plantColumns.environment_requirements_source) {
    await queryInterface.addColumn(
      'plants',
      'environment_requirements_source',
      { type: DataTypes.STRING(20), allowNull: true },
    );
  }

  const transaction = await queryInterface.sequelize.transaction();
  try {
    await seedSpeciesCatalog(queryInterface, transaction);
    await transaction.commit();
  } catch (error) {
    await transaction.rollback();
    throw error;
  }
};

export const down = async (queryInterface) => {
  const columns = await queryInterface.describeTable('plants');
  if (columns.environment_requirements_source) {
    await queryInterface.removeColumn('plants', 'environment_requirements_source');
  }
  await queryInterface.dropTable('species');
};
