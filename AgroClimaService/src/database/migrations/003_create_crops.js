import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  await queryInterface.createTable(
    'crops',
    {
      id: { type: DataTypes.UUID, primaryKey: true, allowNull: false },
      owner_id: {
        type: DataTypes.CHAR(36),
        allowNull: false,
        references: { model: 'users', key: 'id' },
        onDelete: 'CASCADE',
      },
      name: { type: DataTypes.STRING(100), allowNull: false },
      description: { type: DataTypes.STRING(500), allowNull: true },
      location_latitude: { type: DataTypes.DECIMAL(9, 6), allowNull: false },
      location_longitude: { type: DataTypes.DECIMAL(9, 6), allowNull: false },
      created_at: { type: DataTypes.DATE(3), allowNull: false },
      updated_at: { type: DataTypes.DATE(3), allowNull: false },
    },
    { charset: 'utf8mb4' },
  );

  await queryInterface.addConstraint('crops', {
    fields: ['owner_id', 'name'],
    type: 'unique',
    name: 'uq_crops_owner_name',
  });
  await queryInterface.sequelize.query(
    'ALTER TABLE crops ADD CONSTRAINT chk_crops_latitude CHECK (location_latitude BETWEEN -90 AND 90)',
  );
  await queryInterface.sequelize.query(
    'ALTER TABLE crops ADD CONSTRAINT chk_crops_longitude CHECK (location_longitude BETWEEN -180 AND 180)',
  );

  await queryInterface.createTable(
    'crop_members',
    {
      crop_id: {
        type: DataTypes.UUID,
        primaryKey: true,
        allowNull: false,
        references: { model: 'crops', key: 'id' },
        onDelete: 'CASCADE',
      },
      user_id: {
        type: DataTypes.CHAR(36),
        primaryKey: true,
        allowNull: false,
        references: { model: 'users', key: 'id' },
        onDelete: 'CASCADE',
      },
      shared_at: { type: DataTypes.DATE(3), allowNull: false },
    },
    { charset: 'utf8mb4' },
  );
  await queryInterface.addIndex('crop_members', ['user_id'], { name: 'idx_crop_members_user_id' });

  await queryInterface.addColumn('plants', 'inherits_crop_location', {
    type: DataTypes.BOOLEAN,
    allowNull: false,
    defaultValue: false,
  });
  await queryInterface.addConstraint('plants', {
    fields: ['crop_id'],
    type: 'foreign key',
    name: 'fk_plants_crop',
    references: { table: 'crops', field: 'id' },
    onDelete: 'SET NULL',
    onUpdate: 'CASCADE',
  });
};

export const down = async (queryInterface) => {
  await queryInterface.removeConstraint('plants', 'fk_plants_crop');
  await queryInterface.removeColumn('plants', 'inherits_crop_location');
  await queryInterface.dropTable('crop_members');
  await queryInterface.dropTable('crops');
};
