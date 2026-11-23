import express from 'express';
import { buildContainer } from './container.js';
import { createAuthRoutes } from './routes/authRoutes.js';
import { createUserRoutes } from './routes/userRoutes.js';
import { notFound } from './middlewares/notFound.js';
import { errorHandler } from './middlewares/errorHandler.js';

export const createApp = () => {
  const container = buildContainer();
  const app = express();

  app.disable('x-powered-by');
  app.use(express.json({ limit: '100kb' }));
  app.use('/api/v1', createAuthRoutes(container), createUserRoutes(container));
  app.use(notFound);
  app.use(errorHandler);

  return app;
};
