import { validationError } from '../errors/AppError.js';
import { readPagination } from './queryRules.js';

export const validateSpeciesSearchQuery = (query) => {
  const issues = [];
  const q = typeof query.q === 'string' ? query.q.trim() : '';
  if (q.length < 2 || q.length > 100) {
    issues.push({
      field: 'q',
      issue: 'Must be between 2 and 100 characters',
    });
  }

  const { page, limit } = readPagination(query, issues);
  if (issues.length > 0) {
    throw validationError(issues);
  }
  return { q, page, limit };
};
