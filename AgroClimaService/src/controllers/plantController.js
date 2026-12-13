import {
  validateCreatePlant,
  validateUpdatePlant,
  validatePlantListQuery,
} from '../validators/plantValidator.js';
import { validateUuidParam } from '../validators/queryRules.js';
import {
  toPhoto,
  toPlantCreated,
  toPlantSummary,
  toPlantDetail,
} from '../presenters/plantPresenter.js';
import { toPlantCare } from '../presenters/speciesPresenter.js';
import { validateForecastQuery } from '../validators/userValidator.js';

const plantIdOf = (req) => validateUuidParam(req.params.plantId, 'plantId');

export const createPlantController = ({ plantService }) => ({
  create: async (req, res) => {
    const plant = await plantService.create(req.user.id, validateCreatePlant(req.body));
    res.status(201).json({
      message: 'Plant created successfully',
      error: null,
      plant: toPlantCreated(plant),
    });
  },

  list: async (req, res) => {
    const query = validatePlantListQuery(req.query);
    const { plants, total } = await plantService.list(req.user.id, query);
    res.json({
      message: 'Plants retrieved successfully',
      error: null,
      plants: plants.map(toPlantSummary),
      pagination: { page: query.page, limit: query.limit, total },
    });
  },

  get: async (req, res) => {
    const result = await plantService.get(req.user.id, plantIdOf(req));
    res.json({
      message: 'Plant retrieved successfully',
      error: null,
      plant: toPlantDetail(result),
    });
  },

  getAlerts: async (req, res) => {
    const { days } = validateForecastQuery(req.query);
    const result = await plantService.getAlerts(req.user.id, plantIdOf(req), days);
    res.json({ message: 'Climate alerts retrieved successfully', error: null, ...result });
  },

  getCare: async (req, res) => {
    const species = await plantService.getCare(req.user.id, plantIdOf(req));
    res.json({
      message: 'Plant care retrieved successfully',
      error: null,
      care: toPlantCare(species),
    });
  },

  update: async (req, res) => {
    const result = await plantService.update(
      req.user.id,
      plantIdOf(req),
      validateUpdatePlant(req.body),
    );
    res.json({
      message: 'Plant updated successfully',
      error: null,
      plant: toPlantDetail(result),
    });
  },

  remove: async (req, res) => {
    await plantService.remove(req.user.id, plantIdOf(req));
    res.status(204).send();
  },

  assertUploadAllowed: async (req, res, next) => {
    await plantService.assertCanUpload(req.user.id, plantIdOf(req));
    next();
  },

  uploadPhotos: async (req, res) => {
    const photos = await plantService.uploadPhotos(req.user.id, plantIdOf(req), req.files);
    res.status(201).json({
      message: 'Photos uploaded successfully',
      error: null,
      photos: photos.map(toPhoto),
    });
  },

  deletePhoto: async (req, res) => {
    await plantService.deletePhoto(
      req.user.id,
      plantIdOf(req),
      validateUuidParam(req.params.photoId, 'photoId'),
    );
    res.status(204).send();
  },
});
