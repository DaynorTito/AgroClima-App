import { DataTypes } from 'sequelize';
import { sequelize } from '../config/database.js';
import { User } from './userModel.js';
import { Species } from './speciesModel.js';
import { HEALTH_LEVELS } from '../constants/healthLevels.js';

export const Plant = sequelize.define(
  'Plant',
  {
    id: { type: DataTypes.UUID, defaultValue: DataTypes.UUIDV4, primaryKey: true },
    createdBy: { type: DataTypes.CHAR(36), allowNull: false },
    cropId: { type: DataTypes.UUID, allowNull: true },
    speciesId: { type: DataTypes.STRING(100), allowNull: true },
    environmentRequirements: { type: DataTypes.JSON, allowNull: true },
    environmentRequirementsSource: { type: DataTypes.STRING(20), allowNull: true },
    name: { type: DataTypes.STRING(100), allowNull: false },
    description: { type: DataTypes.STRING(500), allowNull: true },
    type: { type: DataTypes.STRING(50), allowNull: false },
    age: { type: DataTypes.INTEGER.UNSIGNED, allowNull: true },
    health: {
      type: DataTypes.ENUM(...HEALTH_LEVELS),
      allowNull: false,
      defaultValue: 'Healthy',
    },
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
    inheritsCropLocation: { type: DataTypes.BOOLEAN, allowNull: false, defaultValue: false },
  },
  {
    tableName: 'plants',
    timestamps: true,
  },
);

export const PlantPhoto = sequelize.define(
  'PlantPhoto',
  {
    id: { type: DataTypes.UUID, defaultValue: DataTypes.UUIDV4, primaryKey: true },
    plantId: { type: DataTypes.UUID, allowNull: false },
    url: { type: DataTypes.STRING(500), allowNull: false },
    publicId: { type: DataTypes.STRING(255), allowNull: false },
  },
  {
    tableName: 'plant_photos',
    timestamps: true,
    createdAt: 'uploadedAt',
    updatedAt: false,
  },
);

Plant.hasMany(PlantPhoto, { foreignKey: 'plantId', as: 'photos', onDelete: 'CASCADE' });
PlantPhoto.belongsTo(Plant, { foreignKey: 'plantId' });
Plant.belongsTo(Species, { foreignKey: 'speciesId', as: 'species', constraints: false });
User.hasMany(Plant, { foreignKey: 'createdBy', as: 'plants', onDelete: 'CASCADE' });
Plant.belongsTo(User, { foreignKey: 'createdBy', as: 'owner', onDelete: 'CASCADE' });
