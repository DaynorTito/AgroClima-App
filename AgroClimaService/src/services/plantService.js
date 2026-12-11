import { randomUUID } from 'node:crypto';
import { AppError } from '../errors/AppError.js';
import { detectImageType } from '../utils/imageSignature.js';

const MAX_PHOTOS_PER_PLANT = 20;

export const createPlantService = ({
  plantRepository,
  cropAccess,
  photoStorage,
  climateAlertService,
  speciesRepository,
}) => {
  const requirementsFromSpecies = (species) => {
    const requirements = {};
    if (species.temperatureMinC !== null) {
      requirements.temperatureMinC = species.temperatureMinC;
    }
    if (species.temperatureMaxC !== null) {
      requirements.temperatureMaxC = species.temperatureMaxC;
    }
    if (species.humidityMinPercent !== null) {
      requirements.humidityMinPercent = species.humidityMinPercent;
    }
    if (species.humidityMaxPercent !== null) {
      requirements.humidityMaxPercent = species.humidityMaxPercent;
    }
    if (species.precipitationMinMm !== null) {
      requirements.precipitationMinMm = species.precipitationMinMm;
    }
    if (species.precipitationMaxMm !== null) {
      requirements.precipitationMaxMm = species.precipitationMaxMm;
    }
    return Object.keys(requirements).length > 0 ? requirements : null;
  };

  const resolveSpeciesLink = async (speciesId, field = 'speciesId') => {
    if (speciesId === undefined || speciesId === null) {
      return null;
    }
    const species = await speciesRepository.findById(speciesId);
    if (!species) {
      throw new AppError(400, 'VALIDATION_ERROR', 'Validation failed', [
        { field, issue: 'Species not found' },
      ]);
    }
    return species;
  };

  const resolveRole = async (plant, userId) => {
    if (plant.createdBy === userId) {
      return 'owner';
    }
    if (!plant.cropId) {
      return null;
    }
    const membership = await cropAccess.findMembership({ cropId: plant.cropId, userId });
    return membership?.role ?? null;
  };

  const loadPlant = async (plantId) => {
    const plant = await plantRepository.findById(plantId);
    if (!plant) {
      throw new AppError(404, 'NOT_FOUND', 'Plant not found');
    }
    return plant;
  };

  const getReadable = async (userId, plantId) => {
    const plant = await loadPlant(plantId);
    if (!(await resolveRole(plant, userId))) {
      throw new AppError(403, 'FORBIDDEN', 'You do not have access to this plant');
    }
    return plant;
  };

  const getModifiable = async (userId, plantId) => {
    const plant = await loadPlant(plantId);
    if ((await resolveRole(plant, userId)) !== 'owner') {
      throw new AppError(403, 'FORBIDDEN', 'You are not allowed to modify this plant');
    }
    return plant;
  };

  const assertCropOwner = async (cropId, userId) => {
    const membership = await cropAccess.findMembership({ cropId, userId });
    if (!membership) {
      throw new AppError(404, 'NOT_FOUND', 'Crop not found');
    }
    if (membership.role !== 'owner') {
      throw new AppError(403, 'FORBIDDEN', 'You do not own this crop');
    }
  };

  const requireStorage = () => {
    if (!photoStorage) {
      throw new AppError(
        503,
        'PHOTO_STORAGE_NOT_CONFIGURED',
        'Photo storage is not configured',
      );
    }
  };

  const removeFromStorage = async (photos) => {
    if (!photoStorage || photos.length === 0) {
      return;
    }
    const results = await Promise.allSettled(
      photos.map((photo) => photoStorage.remove(photo.publicId)),
    );
    for (const result of results) {
      if (result.status === 'rejected') {
        console.error(`Photo cleanup failed: ${result.reason.message}`);
      }
    }
  };

  const withPhotos = async (plant) => ({
    plant,
    photos: await plantRepository.listPhotos(plant.id),
  });

  return {
    async create(userId, dto) {
      if (dto.cropId) {
        await assertCropOwner(dto.cropId, userId);
      }
      const species = await resolveSpeciesLink(dto.speciesId);
      const environmentRequirements =
        species ? requirementsFromSpecies(species) : dto.environmentRequirements ?? null;
      return plantRepository.create({
        id: randomUUID(),
        createdBy: userId,
        name: dto.name,
        description: dto.description ?? null,
        type: dto.type,
        age: dto.age ?? null,
        locationLatitude: dto.locationLatitude,
        locationLongitude: dto.locationLongitude,
        cropId: dto.cropId ?? null,
        speciesId: species?.id ?? dto.speciesId ?? null,
        environmentRequirements,
        environmentRequirementsSource: species ? 'species' : null,
      });
    },

    async list(userId, query) {
      const accessibleCropIds = await cropAccess.listAccessibleCropIds(userId);
      return plantRepository.list({ userId, accessibleCropIds, ...query });
    },

    async get(userId, plantId) {
      return withPhotos(await getReadable(userId, plantId));
    },

    async getAlerts(userId, plantId, days) {
      const plant = await getReadable(userId, plantId);
      return climateAlertService.getAlertsForPlants([plant], days);
    },

    async getCare(userId, plantId) {
      const plant = await getReadable(userId, plantId);
      if (!plant.speciesId) {
        throw new AppError(
          422,
          'SPECIES_NOT_LINKED',
          'No species is linked to this plant',
        );
      }
      const species = await speciesRepository.findById(plant.speciesId);
      if (!species) {
        throw new AppError(
          404,
          'PLANT_CARE_NOT_FOUND',
          'No care data found for this plant species',
        );
      }

      const care = {
        temperatureMinC: species.temperatureMinC,
        temperatureMaxC: species.temperatureMaxC,
        humidityMinPercent: species.humidityMinPercent,
        humidityMaxPercent: species.humidityMaxPercent,
        wateringIntervalDays: species.wateringIntervalDays,
        sunlight: species.sunlight,
        notes: species.notes,
        source: species.source,
        sourceRef: species.sourceRef,
      };
      const careFieldsExceptSource = [
        care.temperatureMinC,
        care.temperatureMaxC,
        care.humidityMinPercent,
        care.humidityMaxPercent,
        care.wateringIntervalDays,
        care.sunlight,
        care.notes,
        care.sourceRef,
      ];
      if (careFieldsExceptSource.every((value) => value === null || value === undefined)) {
        throw new AppError(
          404,
          'PLANT_CARE_NOT_FOUND',
          'No care data found for this plant species',
        );
      }
      return care;
    },

    async update(userId, plantId, fields) {
      await getModifiable(userId, plantId);
      if (fields.cropId) {
        await assertCropOwner(fields.cropId, userId);
      }
      let values =
        fields.locationLatitude !== undefined || fields.cropId !== undefined
          ? { ...fields, inheritsCropLocation: false }
          : fields;
      if (Object.hasOwn(fields, 'speciesId')) {
        if (fields.speciesId === null) {
          const plant = await loadPlant(plantId);
          if (plant.environmentRequirementsSource === 'species') {
            values = {
              ...values,
              environmentRequirements: null,
              environmentRequirementsSource: null,
            };
          } else {
            values = {
              ...values,
              environmentRequirementsSource: null,
            };
          }
        } else {
          const species = await resolveSpeciesLink(fields.speciesId);
          values = {
            ...values,
            environmentRequirements: requirementsFromSpecies(species),
            environmentRequirementsSource: 'species',
          };
        }
      } else if (Object.hasOwn(fields, 'environmentRequirements')) {
        values = {
          ...values,
          environmentRequirementsSource: null,
        };
      }
      await plantRepository.update(plantId, values);
      return withPhotos(await loadPlant(plantId));
    },

    async createMany({ userId, crop, plants }) {
      const rows = [];
      for (let index = 0; index < plants.length; index += 1) {
        const plant = plants[index];
        const inheritsLocation = plant.locationLatitude === undefined;
        const species = await resolveSpeciesLink(
          plant.speciesId,
          `plants[${index}].speciesId`,
        );
        rows.push({
          id: randomUUID(),
          createdBy: userId,
          cropId: crop.id,
          name: plant.name,
          description: plant.description ?? null,
          type: plant.type,
          age: plant.age ?? null,
          speciesId: species?.id ?? plant.speciesId ?? null,
          environmentRequirements:
            species ? requirementsFromSpecies(species) : plant.environmentRequirements ?? null,
          environmentRequirementsSource: species ? 'species' : null,
          locationLatitude: inheritsLocation ? crop.locationLatitude : plant.locationLatitude,
          locationLongitude: inheritsLocation ? crop.locationLongitude : plant.locationLongitude,
          inheritsCropLocation: inheritsLocation,
        });
      }
      return plantRepository.createMany(rows);
    },

    async listByCrop(userId, cropId, query) {
      return plantRepository.list({ userId, accessibleCropIds: [cropId], ...query, cropId });
    },

    async syncInheritedLocation(cropId, latitude, longitude) {
      await plantRepository.updateInheritedLocation(cropId, latitude, longitude);
    },

    async listPhotosOfCrop(cropId) {
      return plantRepository.listPhotosByCrop(cropId);
    },

    async discardPhotos(photos) {
      await removeFromStorage(photos);
    },

    async remove(userId, plantId) {
      await getModifiable(userId, plantId);
      const photos = await plantRepository.listPhotos(plantId);
      await plantRepository.deleteById(plantId);
      await removeFromStorage(photos);
    },

    async assertCanUpload(userId, plantId) {
      requireStorage();
      await getModifiable(userId, plantId);
    },

    async uploadPhotos(userId, plantId, files) {
      requireStorage();
      await getModifiable(userId, plantId);

      if (!files || files.length === 0) {
        throw new AppError(400, 'VALIDATION_ERROR', 'Validation failed', [
          { field: 'photos', issue: 'At least one file is required' },
        ]);
      }

      const candidates = files.map((file) => ({
        file,
        mimeType: detectImageType(file.buffer),
      }));
      if (candidates.some((candidate) => !candidate.mimeType)) {
        throw new AppError(400, 'VALIDATION_ERROR', 'Validation failed', [
          { field: 'photos', issue: 'Files must be valid JPEG or PNG images' },
        ]);
      }

      const currentCount = await plantRepository.countPhotos(plantId);
      if (currentCount + files.length > MAX_PHOTOS_PER_PLANT) {
        throw new AppError(
          422,
          'BUSINESS_RULE_VIOLATION',
          `A plant can have at most ${MAX_PHOTOS_PER_PLANT} photos`,
        );
      }

      const uploaded = [];
      try {
        for (const { file, mimeType } of candidates) {
          uploaded.push(
            await photoStorage.upload({
              buffer: file.buffer,
              mimeType,
              fileName: file.originalname,
            }),
          );
        }
      } catch (error) {
        console.error(`Photo upload failed: ${error.message}`);
        await removeFromStorage(uploaded);
        throw new AppError(502, 'PHOTO_STORAGE_ERROR', 'Photos could not be stored');
      }

      try {
        return await plantRepository.createPhotos(
          uploaded.map((item) => ({
            id: randomUUID(),
            plantId,
            url: item.url,
            publicId: item.publicId,
          })),
        );
      } catch (error) {
        await removeFromStorage(uploaded);
        throw error;
      }
    },

    async deletePhoto(userId, plantId, photoId) {
      await getModifiable(userId, plantId);
      const photo = await plantRepository.findPhoto(plantId, photoId);
      if (!photo) {
        throw new AppError(404, 'NOT_FOUND', 'Photo not found');
      }
      await plantRepository.deletePhotoById(photo.id);
      await removeFromStorage([photo]);
    },
  };
};
