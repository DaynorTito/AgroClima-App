import { validateForecastQuery } from '../validators/userValidator.js';
import {
  validateCreateCrop,
  validateUpdateCrop,
  validateCropLocation,
  validateCropListQuery,
  validateCropPlantsQuery,
  validateDeleteQuery,
  validateAddPlants,
  validateShare,
} from '../validators/cropValidator.js';
import { validateUuidParam } from '../validators/queryRules.js';
import {
  toCropCreated,
  toCropSummary,
  toCropDetail,
  toCropLocation,
  toCropWithPlantIds,
  toCropPlant,
} from '../presenters/cropPresenter.js';
import { toCropPlantCreated, toPhoto } from '../presenters/plantPresenter.js';

const cropIdOf = (req) => validateUuidParam(req.params.cropId, 'cropId');

export const createCropController = ({ cropService }) => ({
  create: async (req, res) => {
    const crop = await cropService.create(req.user.id, validateCreateCrop(req.body));
    res.status(201).json({
      message: 'Crop created successfully',
      error: null,
      crop: toCropCreated(crop),
    });
  },

  list: async (req, res) => {
    const query = validateCropListQuery(req.query);
    const { crops, total } = await cropService.list(req.user.id, query);
    res.json({
      message: 'Crops retrieved successfully',
      error: null,
      crops: crops.map((crop) => toCropSummary(crop, req.user.id)),
      pagination: { page: query.page, limit: query.limit, total },
    });
  },

  get: async (req, res) => {
    const result = await cropService.get(req.user.id, cropIdOf(req));
    res.json({
      message: 'Crop retrieved successfully',
      error: null,
      crop: toCropDetail(result),
    });
  },

  update: async (req, res) => {
    const result = await cropService.update(req.user.id, cropIdOf(req), validateUpdateCrop(req.body));
    res.json({
      message: 'Crop updated successfully',
      error: null,
      crop: toCropDetail(result),
    });
  },

  changeLocation: async (req, res) => {
    const crop = await cropService.changeLocation(
      req.user.id,
      cropIdOf(req),
      validateCropLocation(req.body),
    );
    res.json({
      message: 'Location updated successfully',
      error: null,
      crop: toCropLocation(crop),
    });
  },

  remove: async (req, res) => {
    await cropService.remove(req.user.id, cropIdOf(req), validateDeleteQuery(req.query));
    res.status(204).send();
  },

  uploadPhotos: async (req, res) => {
    const photos = await cropService.uploadPhotos(
      req.user.id,
      cropIdOf(req),
      req.files,
    );
    res.status(201).json({
      message: 'Photos uploaded successfully',
      error: null,
      photos: photos.map(toPhoto),
    });
  },

  deletePhoto: async (req, res) => {
    await cropService.deletePhoto(
      req.user.id,
      cropIdOf(req),
      validateUuidParam(req.params.photoId, 'photoId'),
    );
    res.status(204).send();
  },

  addPlants: async (req, res) => {
    const result = await cropService.addPlants(
      req.user.id,
      cropIdOf(req),
      validateAddPlants(req.body),
    );
    res.status(201).json({
      message: 'Plants added successfully',
      error: null,
      crop: toCropWithPlantIds(result),
      plants: result.plants.map(toCropPlantCreated),
    });
  },

  listPlants: async (req, res) => {
    const query = validateCropPlantsQuery(req.query);
    const { plants, total } = await cropService.listPlants(req.user.id, cropIdOf(req), query);
    res.json({
      message: 'Plants retrieved successfully',
      error: null,
      plants: plants.map(toCropPlant),
      pagination: { page: query.page, limit: query.limit, total },
    });
  },

  getForecast: async (req, res) => {
    const { days } = validateForecastQuery(req.query);
    const forecast = await cropService.getForecast(req.user.id, cropIdOf(req), days);
    res.json({
      message: 'Forecast retrieved successfully',
      error: null,
      forecast,
    });
  },

  getAlerts: async (req, res) => {
    const { days } = validateForecastQuery(req.query);
    const alerts = await cropService.getAlerts(req.user.id, cropIdOf(req), days);
    res.json({ message: 'Climate alerts retrieved successfully', error: null, ...alerts });
  },

  share: async (req, res) => {
    const { usernameEmail } = validateShare(req.body);
    await cropService.share(req.user.id, cropIdOf(req), usernameEmail);
    res.status(201).json({ message: 'Crop shared successfully', error: null });
  },

  unshare: async (req, res) => {
    await cropService.unshare(
      req.user.id,
      cropIdOf(req),
      validateUuidParam(req.params.userId, 'userId'),
    );
    res.status(204).send();
  },
});
