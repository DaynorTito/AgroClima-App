import { toLinkedSpecies } from './speciesPresenter.js';

export const toPhoto = (photo) => ({
  id: photo.id,
  url: photo.url,
  createdAt: photo.uploadedAt.toISOString(),
});

export const toPlantCreated = (plant) => ({
  id: plant.id,
  name: plant.name,
  locationLatitude: plant.locationLatitude,
  locationLongitude: plant.locationLongitude,
  environmentRequirements: plant.environmentRequirements,
  health: plant.health,
  createdAt: plant.createdAt.toISOString(),
});

export const toCropPlantCreated = (plant) => ({
  id: plant.id,
  name: plant.name,
  type: plant.type,
  health: plant.health,
  cropId: plant.cropId,
});

export const toPlantSummary = (plant) => ({
  id: plant.id,
  name: plant.name,
  type: plant.type,
  health: plant.health,
  cropId: plant.cropId,
  species: toLinkedSpecies(plant.species),
  environmentRequirements: plant.environmentRequirements,
  lastUpdated: plant.updatedAt.toISOString(),
});

export const toPlantDetail = ({ plant, photos }) => ({
  id: plant.id,
  name: plant.name,
  description: plant.description,
  type: plant.type,
  age: plant.age,
  locationLatitude: plant.locationLatitude,
  locationLongitude: plant.locationLongitude,
  photos: photos.map(toPhoto),
  health: plant.health,
  cropId: plant.cropId,
  speciesId: plant.speciesId,
  species: toLinkedSpecies(plant.species),
  environmentRequirements: plant.environmentRequirements,
  createdAt: plant.createdAt.toISOString(),
  lastUpdated: plant.updatedAt.toISOString(),
});
