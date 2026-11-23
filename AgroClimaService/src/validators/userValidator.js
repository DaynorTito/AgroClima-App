import { validationError } from '../errors/AppError.js';
import {
  ensureObject,
  throwIfInvalid,
  rejectUnknownFields,
  readString,
  readNumber,
  readBoolean,
  readEnum,
  readIdentifier,
  readPassword,
  readNonEmptySecret,
} from './rules.js';

const URGENCY_LEVELS = ['low', 'medium', 'high', 'so_high'];
const FORECAST_RANGES = ['day', 'week'];
const PROFILE_FIELDS = ['firstName', 'lastName', 'alerts', 'city', 'country'];

export const validateRegistration = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const dto = {
    firstName: readString(data, 'firstName', issues, { required: true, max: 50 }),
    lastName: readString(data, 'lastName', issues, { required: true, max: 50 }),
    usernameEmail: readIdentifier(data, 'usernameEmail', issues),
    password: readPassword(data, 'password', issues),
    alerts: readBoolean(data, 'alerts', issues) ?? true,
    locationLatitude: readNumber(data, 'locationLatitude', issues, {
      required: true,
      min: -90,
      max: 90,
    }),
    locationLongitude: readNumber(data, 'locationLongitude', issues, {
      required: true,
      min: -180,
      max: 180,
    }),
    city: readString(data, 'city', issues, { max: 100 }),
    country: readString(data, 'country', issues, { max: 100 }),
  };

  throwIfInvalid(issues);
  return dto;
};

export const validateLogin = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const usernameEmail = readString(data, 'usernameEmail', issues, { required: true, max: 255 });
  const password = readNonEmptySecret(data, 'password', issues);

  throwIfInvalid(issues);
  return { usernameEmail: usernameEmail.toLowerCase(), password };
};

export const validateProfileUpdate = (body) => {
  const data = ensureObject(body);
  const issues = [];

  rejectUnknownFields(data, PROFILE_FIELDS, issues);

  const candidate = {
    firstName: readString(data, 'firstName', issues, { max: 50 }),
    lastName: readString(data, 'lastName', issues, { max: 50 }),
    alerts: readBoolean(data, 'alerts', issues),
    city: readString(data, 'city', issues, { max: 100 }),
    country: readString(data, 'country', issues, { max: 100 }),
  };

  const fields = Object.fromEntries(
    Object.entries(candidate).filter(([, value]) => value !== undefined),
  );

  if (issues.length === 0 && Object.keys(fields).length === 0) {
    issues.push({ field: 'body', issue: 'At least one field is required' });
  }

  throwIfInvalid(issues);
  return fields;
};

export const validatePasswordChange = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const currentPassword = readNonEmptySecret(data, 'currentPassword', issues);
  const newPassword = readPassword(data, 'newPassword', issues);

  throwIfInvalid(issues);
  return { currentPassword, newPassword };
};

export const validateLocation = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const location = {
    locationLatitude: readNumber(data, 'locationLatitude', issues, {
      required: true,
      min: -90,
      max: 90,
    }),
    locationLongitude: readNumber(data, 'locationLongitude', issues, {
      required: true,
      min: -180,
      max: 180,
    }),
    city: readString(data, 'city', issues, { max: 100 }),
    country: readString(data, 'country', issues, { max: 100 }),
  };

  throwIfInvalid(issues);
  return location;
};

export const validatePreferences = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const preferences = {
    alerts: readBoolean(data, 'alerts', issues, { required: true }),
    notifyOnImprovement: readBoolean(data, 'notifyOnImprovement', issues) ?? false,
    notifyOnWorsening: readBoolean(data, 'notifyOnWorsening', issues) ?? true,
    minUrgency: readEnum(data, 'minUrgency', issues, URGENCY_LEVELS) ?? 'medium',
  };

  throwIfInvalid(issues);
  return preferences;
};

export const validateForecastQuery = (query) => {
  const range = query.range ?? 'day';
  if (typeof range !== 'string' || !FORECAST_RANGES.includes(range)) {
    throw validationError([
      { field: 'range', issue: `Must be one of: ${FORECAST_RANGES.join(', ')}` },
    ]);
  }
  return { range };
};
