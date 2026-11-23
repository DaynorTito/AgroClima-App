import { Router } from 'express';

export const createAuthRoutes = ({ authController, loginLimiter }) => {
  const router = Router();
  router.post('/auth/login', loginLimiter, authController.login);
  return router;
};
