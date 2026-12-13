import { Router } from 'express';
import { uploadPhotos } from '../middlewares/uploadPhotos.js';

export const createCropRoutes = ({ cropController, authenticate }) => {
  const router = Router();

  router.post('/crops', authenticate, cropController.create);
  router.get('/crops', authenticate, cropController.list);
  router.get('/crops/:cropId', authenticate, cropController.get);
  router.patch('/crops/:cropId', authenticate, cropController.update);
  router.delete('/crops/:cropId', authenticate, cropController.remove);
  router.put('/crops/:cropId/location', authenticate, cropController.changeLocation);
  router.post('/crops/:cropId/photos', authenticate, uploadPhotos, cropController.uploadPhotos);
  router.delete('/crops/:cropId/photos/:photoId', authenticate, cropController.deletePhoto);

  router.post('/crops/:cropId/plants', authenticate, cropController.addPlants);
  router.get('/crops/:cropId/plants', authenticate, cropController.listPlants);
  router.get('/crops/:cropId/forecast', authenticate, cropController.getForecast);
  router.get('/crops/:cropId/alerts', authenticate, cropController.getAlerts);

  router.post('/crops/:cropId/users', authenticate, cropController.share);
  router.delete('/crops/:cropId/users/:userId', authenticate, cropController.unshare);

  return router;
};
