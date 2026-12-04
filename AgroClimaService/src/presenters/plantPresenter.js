export const toPhoto = (photo) => ({
  id: photo.id,
  url: photo.url,
  uploadedAt: photo.uploadedAt.toISOString(),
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

export const toPlantSummary = (plant) => ({
  id: plant.id,
  name: plant.name,
  type: plant.type,
  health: plant.health,
  cropId: plant.cropId,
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
  environmentRequirements: plant.environmentRequirements,
  createdAt: plant.createdAt.toISOString(),
  lastUpdated: plant.updatedAt.toISOString(),
});
