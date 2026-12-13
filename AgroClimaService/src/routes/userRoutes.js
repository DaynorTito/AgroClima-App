import { Router } from 'express';

export const createUserRoutes = ({ userController, authenticate }) => {
  const router = Router();

  router.post('/users', userController.register);

  router.get('/users/me', authenticate, userController.getProfile);
  router.patch('/users/me', authenticate, userController.updateProfile);
  router.delete('/users/me', authenticate, userController.deleteAccount);

  router.put('/users/me/password', authenticate, userController.changePassword);
  router.put('/users/me/location', authenticate, userController.changeLocation);
  router.get('/users/me/forecast', authenticate, userController.getForecast);

  router.get('/users/me/alert-preferences', authenticate, userController.getPreferences);
  router.put('/users/me/alert-preferences', authenticate, userController.updatePreferences);
  router.patch('/users/me/alert-preferences', authenticate, userController.patchPreferences);

  return router;
};
