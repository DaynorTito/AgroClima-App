import { HEALTH_LEVELS } from '../constants/healthLevels.js';
import { toLinkedSpecies } from './speciesPresenter.js';
import { toPhoto } from './plantPresenter.js';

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
  createdAt: crop.createdAt.toISOString(),
  thumbnailUrl: crop.thumbnailUrl ?? null,
  lastUpdated: crop.updatedAt.toISOString(),
});

export const toCropDetail = ({ crop, activeAlerts, role }) => ({
  id: crop.id,
  name: crop.name,
  description: crop.description,
  locationLatitude: crop.locationLatitude,
  locationLongitude: crop.locationLongitude,
  health: healthFromRank(crop.healthRank),
  role,
  plants: crop.plantIds,
  users: [crop.ownerId, ...crop.memberIds],
  activeAlerts,
  photos: (crop.photos ?? []).map(toPhoto),
  createdAt: crop.createdAt.toISOString(),
  lastUpdated: crop.updatedAt.toISOString(),
});

export const toCropLocation = (crop) => ({
  id: crop.id,
  locationLatitude: crop.locationLatitude,
  locationLongitude: crop.locationLongitude,
});

export const toCropWithPlantIds = ({ crop }) => ({
  id: crop.id,
  name: crop.name,
  plants: crop.plantIds,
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
  species: toLinkedSpecies(plant.species),
  thumbnailUrl: plant.thumbnailUrl ?? null,
  environmentRequirements: plant.environmentRequirements,
  createdAt: plant.createdAt.toISOString(),
  lastUpdated: plant.updatedAt.toISOString(),
});
