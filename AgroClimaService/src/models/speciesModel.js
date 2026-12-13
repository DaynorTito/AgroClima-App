import { DataTypes } from 'sequelize';
import { sequelize } from '../config/database.js';

export const Species = sequelize.define(
  'Species',
  {
    id: { type: DataTypes.STRING(100), primaryKey: true },
    commonName: { type: DataTypes.STRING(100), allowNull: false },
    scientificName: { type: DataTypes.STRING(150), allowNull: false },
    category: { type: DataTypes.STRING(100), allowNull: true },
    aliases: { type: DataTypes.JSON, allowNull: false },
    temperatureMinC: { type: DataTypes.FLOAT, allowNull: true },
    temperatureMaxC: { type: DataTypes.FLOAT, allowNull: true },
    humidityMinPercent: { type: DataTypes.FLOAT, allowNull: true },
    humidityMaxPercent: { type: DataTypes.FLOAT, allowNull: true },
    precipitationMinMm: { type: DataTypes.FLOAT, allowNull: true },
    precipitationMaxMm: { type: DataTypes.FLOAT, allowNull: true },
    wateringIntervalDays: { type: DataTypes.INTEGER, allowNull: true },
    sunlight: { type: DataTypes.TEXT, allowNull: true },
    notes: { type: DataTypes.TEXT, allowNull: true },
    source: { type: DataTypes.STRING(255), allowNull: false },
    sourceRef: { type: DataTypes.STRING(1000), allowNull: true },
    license: { type: DataTypes.STRING(100), allowNull: false },
  },
  {
    tableName: 'species',
    timestamps: true,
  },
);
