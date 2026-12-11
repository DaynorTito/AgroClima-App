import { HEALTH_LEVELS } from '../constants/healthLevels.js';
import {
  ensureObject,
  throwIfInvalid,
  rejectUnknownFields,
  readString,
  readNumber,
  readEnum,
} from './rules.js';
import {
  readUuid,
  readPagination,
  readSort,
  readQueryString,
  readQueryEnum,
  readQueryUuid,
} from './queryRules.js';
import { readEnvironmentRequirements } from './environmentRequirements.js';

const MAX_AGE_MONTHS = 2147483647;
const SORT_FIELDS = ['name', 'age', 'createdAt', 'lastUpdated'];
const DEFAULT_SORT = { field: 'lastUpdated', direction: 'DESC' };
const UPDATE_FIELDS = [
  'name',
  'description',
  'type',
  'age',
  'locationLatitude',
  'locationLongitude',
  'cropId',
  'speciesId',
  'health',
  'environmentRequirements',
];

const readInteger = (body, field, issues, options) => {
  const value = readNumber(body, field, issues, options);
  if (value !== undefined && !Number.isInteger(value)) {
    issues.push({ field, issue: 'Must be an integer' });
    return undefined;
  }
  return value;
};

const readNullableString = (body, field, issues, options) =>
  body[field] === null ? null : readString(body, field, issues, options);

export const validateCreatePlant = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const dto = {
    name: readString(data, 'name', issues, { required: true, max: 100 }),
    description: readNullableString(data, 'description', issues, { max: 500 }),
    type: readString(data, 'type', issues, { required: true, max: 50 }),
    age: readInteger(data, 'age', issues, { min: 0, max: MAX_AGE_MONTHS }),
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
    cropId: readUuid(data, 'cropId', issues, { nullable: true }) ?? null,
    speciesId: readString(data, 'speciesId', issues, { max: 100 }),
    environmentRequirements: readEnvironmentRequirements(data.environmentRequirements, issues),
  };

  throwIfInvalid(issues);
  return dto;
};

export const validateUpdatePlant = (body) => {
  const data = ensureObject(body);
  const issues = [];

  rejectUnknownFields(data, UPDATE_FIELDS, issues);

  const candidate = {
    name: readString(data, 'name', issues, { max: 100 }),
    description: readNullableString(data, 'description', issues, { max: 500 }),
    type: readString(data, 'type', issues, { max: 50 }),
    age: readInteger(data, 'age', issues, { min: 0, max: MAX_AGE_MONTHS }),
    locationLatitude: readNumber(data, 'locationLatitude', issues, { min: -90, max: 90 }),
    locationLongitude: readNumber(data, 'locationLongitude', issues, { min: -180, max: 180 }),
    cropId: readUuid(data, 'cropId', issues, { nullable: true }),
    speciesId: readNullableString(data, 'speciesId', issues, { max: 100 }),
    environmentRequirements: readEnvironmentRequirements(data.environmentRequirements, issues),
    health: readEnum(data, 'health', issues, HEALTH_LEVELS),
  };

  const hasLatitude = data.locationLatitude !== undefined && data.locationLatitude !== null;
  const hasLongitude = data.locationLongitude !== undefined && data.locationLongitude !== null;
  if (hasLatitude && !hasLongitude) {
    issues.push({ field: 'locationLongitude', issue: 'Must be sent together with latitude' });
  }
  if (hasLongitude && !hasLatitude) {
    issues.push({ field: 'locationLatitude', issue: 'Must be sent together with longitude' });
  }

  const fields = Object.fromEntries(
    Object.entries(candidate).filter(([, value]) => value !== undefined),
  );

  if (issues.length === 0 && Object.keys(fields).length === 0) {
    issues.push({ field: 'body', issue: 'At least one field is required' });
  }

  throwIfInvalid(issues);
  return fields;
};

export const validatePlantListQuery = (query) => {
  const issues = [];
  const { page, limit } = readPagination(query, issues);

  const result = {
    page,
    limit,
    cropId: readQueryUuid(query, 'cropId', issues),
    type: readQueryString(query, 'type', issues, { max: 50 }),
    health: readQueryEnum(query, 'health', issues, HEALTH_LEVELS),
    q: readQueryString(query, 'q', issues, { max: 100 }),
    sort: readSort(query, issues, SORT_FIELDS, DEFAULT_SORT),
  };

  throwIfInvalid(issues);
  return result;
};
