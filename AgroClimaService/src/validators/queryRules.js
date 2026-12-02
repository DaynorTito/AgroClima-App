import { validationError } from '../errors/AppError.js';

const UUID_REGEX = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export const isUuid = (value) => typeof value === 'string' && UUID_REGEX.test(value);

export const validateUuidParam = (value, field) => {
  if (!isUuid(value)) {
    throw validationError([{ field, issue: 'Must be a valid UUID' }]);
  }
  return value;
};

export const readUuid = (body, field, issues, { nullable = false } = {}) => {
  const value = body[field];
  if (value === undefined) {
    return undefined;
  }
  if (value === null) {
    if (nullable) {
      return null;
    }
    issues.push({ field, issue: 'Must not be null' });
    return undefined;
  }
  if (!isUuid(value)) {
    issues.push({ field, issue: 'Must be a valid UUID' });
    return undefined;
  }
  return value;
};

const readQueryInteger = (query, field, issues, { min, max, fallback }) => {
  const raw = query[field];
  if (raw === undefined) {
    return fallback;
  }
  const value = typeof raw === 'string' && /^\d+$/.test(raw) ? Number(raw) : Number.NaN;
  if (!Number.isInteger(value) || value < min || value > max) {
    issues.push({ field, issue: `Must be an integer between ${min} and ${max}` });
    return fallback;
  }
  return value;
};

export const readPagination = (query, issues, { defaultLimit = 20, maxLimit = 100 } = {}) => ({
  page: readQueryInteger(query, 'page', issues, { min: 1, max: 1000000, fallback: 1 }),
  limit: readQueryInteger(query, 'limit', issues, {
    min: 1,
    max: maxLimit,
    fallback: defaultLimit,
  }),
});

export const readSort = (query, issues, allowedFields, fallback) => {
  const raw = query.sort;
  if (raw === undefined) {
    return fallback;
  }
  const descending = typeof raw === 'string' && raw.startsWith('-');
  const field = typeof raw === 'string' ? (descending ? raw.slice(1) : raw) : undefined;
  if (!allowedFields.includes(field)) {
    issues.push({
      field: 'sort',
      issue: `Must be one of: ${allowedFields.join(', ')} (prefix "-" for descending)`,
    });
    return fallback;
  }
  return { field, direction: descending ? 'DESC' : 'ASC' };
};

export const readQueryString = (query, field, issues, { max }) => {
  const raw = query[field];
  if (raw === undefined) {
    return undefined;
  }
  if (typeof raw !== 'string' || raw.trim().length === 0 || raw.length > max) {
    issues.push({ field, issue: `Must be a non-empty string of at most ${max} characters` });
    return undefined;
  }
  return raw.trim();
};

export const readQueryEnum = (query, field, issues, values) => {
  const raw = query[field];
  if (raw === undefined) {
    return undefined;
  }
  if (!values.includes(raw)) {
    issues.push({ field, issue: `Must be one of: ${values.join(', ')}` });
    return undefined;
  }
  return raw;
};

export const readQueryUuid = (query, field, issues) => {
  const raw = query[field];
  if (raw === undefined) {
    return undefined;
  }
  if (!isUuid(raw)) {
    issues.push({ field, issue: 'Must be a valid UUID' });
    return undefined;
  }
  return raw;
};
