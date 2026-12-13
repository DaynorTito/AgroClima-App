import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  const tables = await queryInterface.showAllTables();
  const tableExists = tables.some((table) => String(table).toLowerCase() === 'crop_photos');

  if (!tableExists) {
    await queryInterface.createTable(
      'crop_photos',
      {
        id: { type: DataTypes.UUID, primaryKey: true, allowNull: false },
        crop_id: {
          type: DataTypes.UUID,
          allowNull: false,
          references: { model: 'crops', key: 'id' },
          onDelete: 'CASCADE',
        },
        url: { type: DataTypes.STRING(500), allowNull: false },
        public_id: { type: DataTypes.STRING(255), allowNull: false },
        uploaded_at: { type: DataTypes.DATE(3), allowNull: false },
      },
      { charset: 'utf8mb4' },
    );
  }

  const indexes = await queryInterface.showIndex('crop_photos');
  if (!indexes.some(({ name }) => name === 'idx_crop_photos_crop_id')) {
    await queryInterface.addIndex('crop_photos', ['crop_id'], { name: 'idx_crop_photos_crop_id' });
  }
};

export const down = async () => {};
