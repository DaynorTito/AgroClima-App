import rateLimit from 'express-rate-limit';
import { AppError } from '../errors/AppError.js';

export const createLoginLimiter = ({ windowMs, max }) =>
  rateLimit({
    windowMs,
    limit: max,
    standardHeaders: true,
    legacyHeaders: false,
    skipSuccessfulRequests: true,
    handler: (req, res, next) => {
      next(new AppError(429, 'RATE_LIMITED', 'Too many failed attempts, try again later'));
    },
  });
  