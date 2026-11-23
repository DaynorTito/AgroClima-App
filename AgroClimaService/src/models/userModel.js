import { DataTypes } from 'sequelize';
import { sequelize } from '../config/database.js';

export const User = sequelize.define(
  'User',
  {
    id: {
      type: DataTypes.UUID,
      defaultValue: DataTypes.UUIDV4,
      primaryKey: true,
    },
    firstName: { type: DataTypes.STRING(50), allowNull: false },
    lastName: { type: DataTypes.STRING(50), allowNull: false },
    usernameEmail: { type: DataTypes.STRING(255), allowNull: false, unique: true },
    passwordHash: { type: DataTypes.STRING(255), allowNull: false },
    alerts: { type: DataTypes.BOOLEAN, allowNull: false, defaultValue: true },
    notifyOnImprovement: { type: DataTypes.BOOLEAN, allowNull: false, defaultValue: false },
    notifyOnWorsening: { type: DataTypes.BOOLEAN, allowNull: false, defaultValue: true },
    minUrgency: {
      type: DataTypes.ENUM('low', 'medium', 'high', 'so_high'),
      allowNull: false,
      defaultValue: 'medium',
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
    city: { type: DataTypes.STRING(100), allowNull: true },
    country: { type: DataTypes.STRING(100), allowNull: true },
  },
  {
    tableName: 'users',
    timestamps: true,
  },
);
