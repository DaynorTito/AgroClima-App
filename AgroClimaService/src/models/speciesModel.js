import { DataTypes } from 'sequelize';
import { sequelize } from '../config/database.js';

export const Species = sequelize.define(
  'Species',
  {
    id: { type: DataTypes.STRING(100), primaryKey: true, allowNull: false },
    commonName: { type: DataTypes.STRING(100), allowNull: false },
    scientificName: { type: DataTypes.STRING(150), allowNull: false },
    category: { type: DataTypes.STRING(100), allowNull: true },
    aliases: { type: DataTypes.JSON, allowNull: false, defaultValue: [] },
    temperatureMinC: { type: DataTypes.DOUBLE, allowNull: true },
    temperatureMaxC: { type: DataTypes.DOUBLE, allowNull: true },
    humidityMinPercent: { type: DataTypes.INTEGER, allowNull: true },
    humidityMaxPercent: { type: DataTypes.INTEGER, allowNull: true },
    precipitationMinMm: { type: DataTypes.DOUBLE, allowNull: true },
    precipitationMaxMm: { type: DataTypes.DOUBLE, allowNull: true },
    wateringIntervalDays: { type: DataTypes.INTEGER, allowNull: true },
    sunlight: { type: DataTypes.STRING(255), allowNull: true },
    notes: { type: DataTypes.TEXT, allowNull: true },
    source: { type: DataTypes.TEXT, allowNull: false },
    sourceRef: { type: DataTypes.TEXT, allowNull: true },
    license: { type: DataTypes.STRING(255), allowNull: false },
  },
  {
    tableName: 'species',
    timestamps: true,
  },
);
