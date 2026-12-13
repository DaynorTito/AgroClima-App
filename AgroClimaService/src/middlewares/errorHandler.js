import { AppError } from '../errors/AppError.js';

export const errorHandler = (error, req, res, next) => {
  if (error instanceof AppError) {
    const body = { code: error.code };
    if (error.details) {
      body.details = error.details;
    }
    return res.status(error.status).json({ message: error.message, error: body });
  }

  if (error.type === 'entity.parse.failed') {
    return res.status(400).json({
      message: 'Malformed JSON body',
      error: { code: 'VALIDATION_ERROR' },
    });
  }

  if (error.type === 'entity.too.large') {
    return res.status(413).json({
      message: 'Request body too large',
      error: { code: 'VALIDATION_ERROR' },
    });
  }

  const databaseErrorCode = error.original?.code ?? error.parent?.code;
  console.error(
    `Unhandled error${databaseErrorCode ? ` (${databaseErrorCode})` : ''}: ${error.stack ?? error.message}`,
  );
  return res.status(500).json({
    message: 'Internal server error',
    error: { code: 'INTERNAL_ERROR' },
  });
};
