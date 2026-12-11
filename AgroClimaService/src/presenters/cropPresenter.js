import { HEALTH_LEVELS } from '../constants/healthLevels.js';

const healthFromRank = (rank) => HEALTH_LEVELS[(Number(rank) || 1) - 1];

export const toCropCreated = (crop) => ({
  id: crop.id,
  name: crop.name,
  health: HEALTH_LEVELS[0],
});

export const toCropSummary = (crop, userId) => ({
  id: crop.id,
  name: crop.name,
  health: healthFromRank(crop.healthRank),
  plantCount: Number(crop.plantCount),
  role: crop.ownerId === userId ? 'owner' : 'member',
  lastUpdated: crop.updatedAt.toISOString(),
});

export const toCropDetail = ({ crop, activeAlerts }) => ({
  id: crop.id,
  name: crop.name,
  description: crop.description,
  locationLatitude: crop.locationLatitude,
  locationLongitude: crop.locationLongitude,
  health: healthFromRank(crop.healthRank),
  plants: crop.plantIds,
  users: [crop.ownerId, ...crop.memberIds],
  activeAlerts,
  createdAt: crop.createdAt.toISOString(),
  lastUpdated: crop.updatedAt.toISOString(),
});

export const toCropLocation = (crop) => ({
  id: crop.id,
  locationLatitude: crop.locationLatitude,
  locationLongitude: crop.locationLongitude,
});

export const toCropWithPlantIds = ({ crop, plants }) => ({
  id: crop.id,
  name: crop.name,
  plants: plants.map((plant) => plant.id),
});

export const toCreatedPlant = (plant) => ({
  id: plant.id,
  name: plant.name,
  type: plant.type,
  health: plant.health,
  cropId: plant.cropId,
});

export const toCropPlant = (plant) => ({
  id: plant.id,
  name: plant.name,
  description: plant.description,
  type: plant.type,
  age: plant.age,
  locationLatitude: plant.locationLatitude,
  locationLongitude: plant.locationLongitude,
  health: plant.health,
  cropId: plant.cropId,
  speciesId: plant.speciesId,
  environmentRequirements: plant.environmentRequirements,
  createdAt: plant.createdAt.toISOString(),
  lastUpdated: plant.updatedAt.toISOString(),
});
