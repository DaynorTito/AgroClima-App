import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  await queryInterface.createTable(
    'plants',
    {
      id: { type: DataTypes.UUID, primaryKey: true, allowNull: false },
      created_by: {
        type: DataTypes.CHAR(36),
        allowNull: false,
        references: { model: 'users', key: 'id' },
        onDelete: 'CASCADE',
      },
      crop_id: { type: DataTypes.UUID, allowNull: true },
      species_id: { type: DataTypes.STRING(100), allowNull: true },
      name: { type: DataTypes.STRING(100), allowNull: false },
      description: { type: DataTypes.STRING(500), allowNull: true },
      type: { type: DataTypes.STRING(50), allowNull: false },
      age: { type: DataTypes.INTEGER.UNSIGNED, allowNull: true },
      health: {
        type: DataTypes.ENUM('Healthy', 'Monitoring', 'Warning', 'Emergency'),
        allowNull: false,
        defaultValue: 'Healthy',
      },
      location_latitude: { type: DataTypes.DECIMAL(9, 6), allowNull: false },
      location_longitude: { type: DataTypes.DECIMAL(9, 6), allowNull: false },
      created_at: { type: DataTypes.DATE(3), allowNull: false },
      updated_at: { type: DataTypes.DATE(3), allowNull: false },
    },
    { charset: 'utf8mb4' },
  );

  await queryInterface.addIndex('plants', ['created_by'], { name: 'idx_plants_created_by' });
  await queryInterface.addIndex('plants', ['crop_id'], { name: 'idx_plants_crop_id' });

  await queryInterface.sequelize.query(
    'ALTER TABLE plants ADD CONSTRAINT chk_plants_latitude CHECK (location_latitude BETWEEN -90 AND 90)',
  );
  await queryInterface.sequelize.query(
    'ALTER TABLE plants ADD CONSTRAINT chk_plants_longitude CHECK (location_longitude BETWEEN -180 AND 180)',
  );

  await queryInterface.createTable(
    'plant_photos',
    {
      id: { type: DataTypes.UUID, primaryKey: true, allowNull: false },
      plant_id: {
        type: DataTypes.UUID,
        allowNull: false,
        references: { model: 'plants', key: 'id' },
        onDelete: 'CASCADE',
      },
      url: { type: DataTypes.STRING(500), allowNull: false },
      public_id: { type: DataTypes.STRING(255), allowNull: false },
      uploaded_at: { type: DataTypes.DATE(3), allowNull: false },
    },
    { charset: 'utf8mb4' },
  );

  await queryInterface.addIndex('plant_photos', ['plant_id'], { name: 'idx_plant_photos_plant_id' });
};

export const down = async (queryInterface) => {
  await queryInterface.dropTable('plant_photos');
  await queryInterface.dropTable('plants');
};
