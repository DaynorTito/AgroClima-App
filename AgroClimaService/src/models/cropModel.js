import { DataTypes } from 'sequelize';
import { sequelize } from '../config/database.js';

export const Crop = sequelize.define(
  'Crop',
  {
    id: { type: DataTypes.UUID, defaultValue: DataTypes.UUIDV4, primaryKey: true },
    ownerId: { type: DataTypes.CHAR(36), allowNull: false },
    name: { type: DataTypes.STRING(100), allowNull: false },
    description: { type: DataTypes.STRING(500), allowNull: true },
    locationLatitude: {
      type: DataTypes.DECIMAL(9, 6),
      allowNull: false,
      validate: { min: -90, max: 90 },
    },
    locationLongitude: {
      type: DataTypes.DECIMAL(9, 6),
      allowNull: false,
      validate: { min: -180, max: 180 },
    },
  },
  {
    tableName: 'crops',
    timestamps: true,
  },
);

export const CropMember = sequelize.define(
  'CropMember',
  {
    cropId: { type: DataTypes.UUID, primaryKey: true, allowNull: false },
    userId: { type: DataTypes.CHAR(36), primaryKey: true, allowNull: false },
  },
  {
    tableName: 'crop_members',
    timestamps: true,
    createdAt: 'sharedAt',
    updatedAt: false,
  },
);

export const CropPhoto = sequelize.define(
  'CropPhoto',
  {
    id: { type: DataTypes.UUID, defaultValue: DataTypes.UUIDV4, primaryKey: true },
    cropId: { type: DataTypes.UUID, allowNull: false },
    url: { type: DataTypes.STRING(500), allowNull: false },
    publicId: { type: DataTypes.STRING(255), allowNull: false },
  },
  {
    tableName: 'crop_photos',
    timestamps: true,
    createdAt: 'uploadedAt',
    updatedAt: false,
  },
);

Crop.hasMany(CropPhoto, { foreignKey: 'cropId', as: 'photos', onDelete: 'CASCADE' });
CropPhoto.belongsTo(Crop, { foreignKey: 'cropId' });
