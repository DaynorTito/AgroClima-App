import { Router } from 'express';

export const createSpeciesRoutes = ({ speciesController, authenticate }) => {
  const router = Router();
  router.get('/species/search', authenticate, speciesController.search);
  return router;
};
