import { DataTypes } from 'sequelize';

export const up = async (queryInterface) => {
  const columns = await queryInterface.describeTable('plants');
  if (!columns.environment_requirements) {
    await queryInterface.addColumn('plants', 'environment_requirements', {
      type: DataTypes.JSON,
      allowNull: true,
    });
  }
};

export const down = async (queryInterface) => {
  const columns = await queryInterface.describeTable('plants');
  if (columns.environment_requirements) {
    await queryInterface.removeColumn('plants', 'environment_requirements');
  }
};
