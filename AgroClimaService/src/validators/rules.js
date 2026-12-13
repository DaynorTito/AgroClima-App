import { validationError } from '../errors/AppError.js';

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const USERNAME_REGEX = /^[A-Za-z0-9]{3,30}$/;

const isPresent = (value) => value !== undefined && value !== null;

export const ensureObject = (body) => {
  if (body === null || typeof body !== 'object' || Array.isArray(body)) {
    throw validationError([{ field: 'body', issue: 'Must be a JSON object' }]);
  }
  return body;
};

export const throwIfInvalid = (issues) => {
  if (issues.length > 0) {
    throw validationError(issues);
  }
};

export const rejectUnknownFields = (body, allowedFields, issues) => {
  for (const field of Object.keys(body)) {
    if (!allowedFields.includes(field)) {
      issues.push({ field, issue: 'Field not allowed here' });
    }
  }
};

export const readString = (body, field, issues, { required = false, min = 1, max }) => {
  const value = body[field];
  if (!isPresent(value)) {
    if (required) {
      issues.push({ field, issue: 'Required' });
    }
    return undefined;
  }
  if (typeof value !== 'string') {
    issues.push({ field, issue: 'Must be a string' });
    return undefined;
  }
  const trimmed = value.trim();
  if (trimmed.length < min || trimmed.length > max) {
    issues.push({ field, issue: `Must be between ${min} and ${max} characters` });
    return undefined;
  }
  return trimmed;
};

export const readNullableString = (body, field, issues, options) =>
  body[field] === null ? null : readString(body, field, issues, options);

export const readNumber = (body, field, issues, { required = false, min, max }) => {
  const value = body[field];
  if (!isPresent(value)) {
    if (required) {
      issues.push({ field, issue: 'Required' });
    }
    return undefined;
  }
  if (typeof value !== 'number' || !Number.isFinite(value)) {
    issues.push({ field, issue: 'Must be a number' });
    return undefined;
  }
  if (value < min || value > max) {
    issues.push({ field, issue: `Must be between ${min} and ${max}` });
    return undefined;
  }
  return value;
};

export const readBoolean = (body, field, issues, { required = false } = {}) => {
  const value = body[field];
  if (!isPresent(value)) {
    if (required) {
      issues.push({ field, issue: 'Required' });
    }
    return undefined;
  }
  if (typeof value !== 'boolean') {
    issues.push({ field, issue: 'Must be a boolean' });
    return undefined;
  }
  return value;
};

export const readEnum = (body, field, issues, values, { required = false } = {}) => {
  const value = body[field];
  if (!isPresent(value)) {
    if (required) {
      issues.push({ field, issue: 'Required' });
    }
    return undefined;
  }
  if (!values.includes(value)) {
    issues.push({ field, issue: `Must be one of: ${values.join(', ')}` });
    return undefined;
  }
  return value;
};

export const readIdentifier = (body, field, issues) => {
  const value = readString(body, field, issues, { required: true, max: 255 });
  if (value !== undefined && !EMAIL_REGEX.test(value) && !USERNAME_REGEX.test(value)) {
    issues.push({ field, issue: 'Invalid format' });
  }
  return value?.toLowerCase();
};

export const readPassword = (body, field, issues) => {
  const value = body[field];
  if (!isPresent(value)) {
    issues.push({ field, issue: 'Required' });
    return undefined;
  }
  if (typeof value !== 'string') {
    issues.push({ field, issue: 'Must be a string' });
    return undefined;
  }
  const strong =
    value.length >= 8 &&
    value.length <= 128 &&
    /[A-Z]/.test(value) &&
    /[a-z]/.test(value) &&
    /\d/.test(value) &&
    /[^A-Za-z0-9]/.test(value);
  if (!strong) {
    issues.push({
      field,
      issue:
        'Must have 8 to 128 characters with an uppercase letter, a lowercase letter, a digit and a symbol',
    });
    return undefined;
  }
  return value;
};

export const readNonEmptySecret = (body, field, issues) => {
  const value = body[field];
  if (typeof value !== 'string' || value.length === 0 || value.length > 128) {
    issues.push({ field, issue: 'Required and must be a non-empty string' });
    return undefined;
  }
  return value;
};
