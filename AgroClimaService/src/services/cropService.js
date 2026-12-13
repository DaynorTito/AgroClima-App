import { randomUUID } from 'node:crypto';
import { AppError } from '../errors/AppError.js';

const MAX_PHOTOS_PER_CROP = 20;

export const createCropService = ({
  cropRepository,
  userRepository,
  plantService,
  forecastService,
  climateAlertService,
  alertGateway,
}) => {
  const loadCrop = async (cropId) => {
    const crop = await cropRepository.findById(cropId);
    if (!crop) {
      throw new AppError(404, 'NOT_FOUND', 'Crop not found');
    }
    return crop;
  };

  const resolveRole = async (crop, userId) => {
    if (crop.ownerId === userId) {
      return 'owner';
    }
    return (await cropRepository.isMember(crop.id, userId)) ? 'member' : null;
  };

  const getReadable = async (userId, cropId) => {
    const crop = await loadCrop(cropId);
    const role = await resolveRole(crop, userId);
    if (!role) {
      throw new AppError(403, 'FORBIDDEN', 'You do not have access to this crop');
    }
    return { crop, role };
  };

  const getOwned = async (userId, cropId) => {
    const { crop, role } = await getReadable(userId, cropId);
    if (role !== 'owner') {
      throw new AppError(403, 'FORBIDDEN', 'Only the owner can perform this action');
    }
    return crop;
  };

  const buildDetail = async (userId, cropId, role) => {
    const crop = await cropRepository.findDetail(cropId);
    if (!crop) {
      throw new AppError(404, 'NOT_FOUND', 'Crop not found');
    }
    const activeAlerts = await alertGateway.countActive({ cropId, userId });
    return { crop, activeAlerts, role };
  };

  return {
    async create(userId, dto) {
      return cropRepository.create({ id: randomUUID(), ownerId: userId, ...dto });
    },

    async list(userId, query) {
      return cropRepository.list({ userId, ...query });
    },

    async get(userId, cropId) {
      const { role } = await getReadable(userId, cropId);
      return buildDetail(userId, cropId, role);
    },

    async update(userId, cropId, fields) {
      await getOwned(userId, cropId);
      await cropRepository.update(cropId, fields);
      return buildDetail(userId, cropId, 'owner');
    },

    async changeLocation(userId, cropId, { locationLatitude, locationLongitude }) {
      await getOwned(userId, cropId);
      await cropRepository.updateLocation(cropId, locationLatitude, locationLongitude);
      await plantService.syncInheritedLocation(cropId, locationLatitude, locationLongitude);
      return loadCrop(cropId);
    },

    async remove(userId, cropId, { deletePlants }) {
      await getOwned(userId, cropId);
      const cropPhotos = await cropRepository.listPhotos(cropId);
      const plantPhotos = deletePlants ? await plantService.listPhotosOfCrop(cropId) : [];
      await cropRepository.deleteById(cropId, { deletePlants });
      await plantService.discardPhotos([...cropPhotos, ...plantPhotos]);
    },

    async uploadPhotos(userId, cropId, files) {
      await getOwned(userId, cropId);
      const currentCount = await cropRepository.countPhotos(cropId);
      if (currentCount + (files?.length ?? 0) > MAX_PHOTOS_PER_CROP) {
        throw new AppError(
          422,
          'BUSINESS_RULE_VIOLATION',
          `A crop can have at most ${MAX_PHOTOS_PER_CROP} photos`,
        );
      }
      const uploaded = await plantService.uploadPhotoFiles(files);
      try {
        return await cropRepository.createPhotos(
          uploaded.map((item) => ({
            id: randomUUID(),
            cropId,
            url: item.url,
            publicId: item.publicId,
          })),
        );
      } catch (error) {
        await plantService.discardPhotos(uploaded);
        throw error;
      }
    },

    async deletePhoto(userId, cropId, photoId) {
      await getOwned(userId, cropId);
      const photo = await cropRepository.findPhoto(cropId, photoId);
      if (!photo) {
        throw new AppError(404, 'NOT_FOUND', 'Photo not found');
      }
      await cropRepository.deletePhotoById(photo.id);
      await plantService.discardPhotos([photo]);
    },

    async addPlants(userId, cropId, plants) {
      const crop = await getOwned(userId, cropId);
      const created = await plantService.createMany({ userId, crop, plants });
      const updatedCrop = await cropRepository.findDetail(cropId);
      if (!updatedCrop) {
        throw new AppError(404, 'NOT_FOUND', 'Crop not found');
      }
      return {
        crop: updatedCrop,
        plants: created,
      };
    },

    async listPlants(userId, cropId, query) {
      await getReadable(userId, cropId);
      return plantService.listByCrop(userId, cropId, query);
    },

    async getForecast(userId, cropId, days) {
      const { crop } = await getReadable(userId, cropId);
      return forecastService.getForecast({
        latitude: crop.locationLatitude,
        longitude: crop.locationLongitude,
        days,
      });
    },

    async getAlerts(userId, cropId, days) {
      await getReadable(userId, cropId);
      const plants = await cropRepository.findPlantsForClimateAlerts(cropId);
      return climateAlertService.getAlertsForPlants(plants, days);
    },

    async share(userId, cropId, usernameEmail) {
      await getOwned(userId, cropId);

      const target = await userRepository.findByUsernameEmail(usernameEmail);
      if (!target) {
        throw new AppError(404, 'NOT_FOUND', 'User not found');
      }
      if (target.id === userId) {
        throw new AppError(
          422,
          'BUSINESS_RULE_VIOLATION',
          'A crop cannot be shared with its owner',
        );
      }
      if (await cropRepository.isMember(cropId, target.id)) {
        throw new AppError(409, 'ALREADY_EXISTS', 'Crop already shared with this user');
      }

      await cropRepository.addMember(cropId, target.id);
    },

    async unshare(userId, cropId, targetUserId) {
      const { crop, role } = await getReadable(userId, cropId);

      if (targetUserId === crop.ownerId) {
        throw new AppError(422, 'BUSINESS_RULE_VIOLATION', 'The owner cannot be removed');
      }
      if (role !== 'owner' && targetUserId !== userId) {
        throw new AppError(403, 'FORBIDDEN', 'You can only remove yourself from this crop');
      }

      const removed = await cropRepository.removeMember(cropId, targetUserId);
      if (!removed) {
        throw new AppError(404, 'NOT_FOUND', 'The user is not a member of this crop');
      }
    },
  };
};
