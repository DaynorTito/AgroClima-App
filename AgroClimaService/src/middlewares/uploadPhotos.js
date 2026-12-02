import multer from 'multer';
import { AppError } from '../errors/AppError.js';

const MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;
const MAX_FILES = 5;
const ALLOWED_MIME_TYPES = ['image/jpeg', 'image/png'];

const photoIssue = (issue) => [{ field: 'photos', issue }];

const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: MAX_FILE_SIZE_BYTES, files: MAX_FILES },
  fileFilter: (req, file, callback) => {
    if (ALLOWED_MIME_TYPES.includes(file.mimetype)) {
      callback(null, true);
      return;
    }
    callback(
      new AppError(
        400,
        'VALIDATION_ERROR',
        'Validation failed',
        photoIssue('Only image/jpeg and image/png are allowed'),
      ),
    );
  },
}).array('photos', MAX_FILES);

export const uploadPhotos = (req, res, next) => {
  upload(req, res, (error) => {
    if (!error) {
      next();
      return;
    }
    if (error instanceof AppError) {
      next(error);
      return;
    }
    if (error.code === 'LIMIT_FILE_SIZE') {
      next(new AppError(413, 'PAYLOAD_TOO_LARGE', 'Each file must be 5 MB or smaller'));
      return;
    }
    if (error instanceof multer.MulterError) {
      next(
        new AppError(
          400,
          'VALIDATION_ERROR',
          'Validation failed',
          photoIssue('Use the field "photos" with at most 5 files'),
        ),
      );
      return;
    }
    next(error);
  });
};
