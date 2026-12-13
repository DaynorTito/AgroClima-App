import { validationError } from '../errors/AppError.js';
import {
  ensureObject,
  throwIfInvalid,
  rejectUnknownFields,
  readString,
  readNullableString,
  readNumber,
  readBoolean,
  readEnum,
  readIdentifier,
  readPassword,
  readNonEmptySecret,
} from './rules.js';

const URGENCY_LEVELS = ['low', 'medium', 'high', 'so_high'];
const FORECAST_RANGES = { day: 1, week: 7 };
const MAX_FORECAST_DAYS = 16;
const PROFILE_FIELDS = ['firstName', 'lastName', 'city', 'country'];
const PREFERENCE_FIELDS = ['alerts', 'notifyOnImprovement', 'notifyOnWorsening', 'minUrgency'];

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
    city: readNullableString(data, 'city', issues, { max: 100 }),
    country: readNullableString(data, 'country', issues, { max: 100 }),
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

export const validatePreferencesPatch = (body) => {
  const data = ensureObject(body);
  const issues = [];

  rejectUnknownFields(data, PREFERENCE_FIELDS, issues);

  const readPatchBoolean = (field) => {
    if (data[field] === null) {
      issues.push({ field, issue: 'Must be a boolean' });
      return undefined;
    }
    return readBoolean(data, field, issues);
  };
  const readPatchUrgency = () => {
    if (data.minUrgency === null) {
      issues.push({
        field: 'minUrgency',
        issue: `Must be one of: ${URGENCY_LEVELS.join(', ')}`,
      });
      return undefined;
    }
    return readEnum(data, 'minUrgency', issues, URGENCY_LEVELS);
  };
  const candidate = {
    alerts: readPatchBoolean('alerts'),
    notifyOnImprovement: readPatchBoolean('notifyOnImprovement'),
    notifyOnWorsening: readPatchBoolean('notifyOnWorsening'),
    minUrgency: readPatchUrgency(),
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

export const validateForecastQuery = (query) => {
  if (query.days !== undefined && query.range !== undefined) {
    throw validationError([{ field: 'days', issue: 'Use either days or range, not both' }]);
  }

  if (query.days !== undefined) {
    const days = typeof query.days === 'string' && /^\d+$/.test(query.days)
      ? Number(query.days)
      : Number.NaN;
    if (!Number.isInteger(days) || days < 1 || days > MAX_FORECAST_DAYS) {
      throw validationError([{ field: 'days', issue: `Must be an integer from 1 to ${MAX_FORECAST_DAYS}` }]);
    }
    return { days };
  }

  const range = query.range ?? 'day';
  if (typeof range !== 'string' || !Object.hasOwn(FORECAST_RANGES, range)) {
    throw validationError([{ field: 'range', issue: 'Must be one of: day, week' }]);
  }
  return { days: FORECAST_RANGES[range] };
};
