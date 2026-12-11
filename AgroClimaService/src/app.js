import express from 'express';
import { buildContainer } from './container.js';
import { createAuthRoutes } from './routes/authRoutes.js';
import { createUserRoutes } from './routes/userRoutes.js';
import { createPlantRoutes } from './routes/plantRoutes.js';
import { notFound } from './middlewares/notFound.js';
import { errorHandler } from './middlewares/errorHandler.js';
import { createCropRoutes } from './routes/cropRoutes.js';
import { createSpeciesRoutes } from './routes/speciesRoutes.js';
import swaggerUi from 'swagger-ui-express';
import { swaggerSpec } from './docs/swaggerSpec.js';

export const createApp = () => {
  const container = buildContainer();
  const app = express();

  app.disable('x-powered-by');
  app.use(express.json({ limit: '100kb' }));
  app.get('/api-docs.json', (_req, res) => res.json(swaggerSpec));
  app.use('/api-docs', swaggerUi.serve, swaggerUi.setup(swaggerSpec));
  app.use(
    '/api/v1',
    createAuthRoutes(container),
    createUserRoutes(container),
    createPlantRoutes(container),
    createCropRoutes(container),
    createSpeciesRoutes(container),

  );
  app.use(notFound);
  app.use(errorHandler);

  return app;
};
