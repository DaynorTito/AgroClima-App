import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  await queryInterface.createTable(
    'species',
    {
      id: { type: DataTypes.STRING(100), primaryKey: true, allowNull: false },
      common_name: { type: DataTypes.STRING(100), allowNull: false },
      scientific_name: { type: DataTypes.STRING(150), allowNull: false },
      category: { type: DataTypes.STRING(100), allowNull: true },
      aliases: { type: DataTypes.JSON, allowNull: false },
      temperature_min_c: { type: DataTypes.DOUBLE, allowNull: true },
      temperature_max_c: { type: DataTypes.DOUBLE, allowNull: true },
      humidity_min_percent: { type: DataTypes.INTEGER, allowNull: true },
      humidity_max_percent: { type: DataTypes.INTEGER, allowNull: true },
      precipitation_min_mm: { type: DataTypes.DOUBLE, allowNull: true },
      precipitation_max_mm: { type: DataTypes.DOUBLE, allowNull: true },
      watering_interval_days: { type: DataTypes.INTEGER, allowNull: true },
      sunlight: { type: DataTypes.STRING(255), allowNull: true },
      notes: { type: DataTypes.TEXT, allowNull: true },
      source: { type: DataTypes.TEXT, allowNull: false },
      source_ref: { type: DataTypes.TEXT, allowNull: true },
      license: { type: DataTypes.STRING(255), allowNull: false },
      created_at: { type: DataTypes.DATE(3), allowNull: false },
      updated_at: { type: DataTypes.DATE(3), allowNull: false },
    },
    { charset: 'utf8mb4' },
  );

  await queryInterface.addIndex('species', ['common_name'], {
    name: 'idx_species_common_name',
  });
  await queryInterface.addIndex('species', ['scientific_name'], {
    name: 'idx_species_scientific_name',
  });
};

export const down = async (queryInterface) => {
  await queryInterface.dropTable('species');
};
