import { Router } from 'express';
import { uploadPhotos } from '../middlewares/uploadPhotos.js';

export const createPlantRoutes = ({ plantController, authenticate }) => {
  const router = Router();

  router.post('/plants', authenticate, plantController.create);
  router.get('/plants', authenticate, plantController.list);
  router.get('/plants/:plantId', authenticate, plantController.get);
  router.get('/plants/:plantId/care', authenticate, plantController.getCare);
  router.get('/plants/:plantId/alerts', authenticate, plantController.getAlerts);
  router.patch('/plants/:plantId', authenticate, plantController.update);
  router.delete('/plants/:plantId', authenticate, plantController.remove);

  router.post(
    '/plants/:plantId/photos',
    authenticate,
    plantController.assertUploadAllowed,
    uploadPhotos,
    plantController.uploadPhotos,
  );
  router.delete('/plants/:plantId/photos/:photoId', authenticate, plantController.deletePhoto);

  return router;
};
