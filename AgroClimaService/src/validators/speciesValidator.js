import { throwIfInvalid } from './rules.js';
import { readPagination } from './queryRules.js';

export const validateSpeciesSearchQuery = (query) => {
  const issues = [];
  const raw = query.q;
  const q = typeof raw === 'string' ? raw.trim() : '';

  if (typeof raw !== 'string' || q.length < 2 || q.length > 100) {
    issues.push({ field: 'q', issue: 'Must be a string between 2 and 100 characters' });
  }

  const pagination = readPagination(query, issues);
  throwIfInvalid(issues);
  return { ...pagination, q };
};
