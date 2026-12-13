import { validationError } from '../errors/AppError.js';
import { HEALTH_LEVELS } from '../constants/healthLevels.js';
import {
  ensureObject,
  throwIfInvalid,
  rejectUnknownFields,
  readString,
  readNullableString,
  readNumber,
  readIdentifier,
} from './rules.js';
import {
  readPagination,
  readSort,
  readQueryString,
  readQueryEnum,
} from './queryRules.js';
import { readEnvironmentRequirements } from './environmentRequirements.js';

const SORT_FIELDS = ['name', 'createdAt', 'lastUpdated'];
const DEFAULT_SORT = { field: 'lastUpdated', direction: 'DESC' };
const UPDATE_FIELDS = ['name', 'description'];
const MAX_PLANTS_PER_REQUEST = 50;
const MAX_AGE_MONTHS = 2147483647;
const PLANT_ITEM_FIELDS = [
  'name',
  'description',
  'type',
  'age',
  'speciesId',
  'locationLatitude',
  'locationLongitude',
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

const isPresent = (value) => value !== undefined && value !== null;

const validatePlantItem = (item, issues) => {
  if (item === null || typeof item !== 'object' || Array.isArray(item)) {
    issues.push({ field: '', issue: 'Must be a JSON object' });
    return undefined;
  }

  rejectUnknownFields(item, PLANT_ITEM_FIELDS, issues);

  const plant = {
    name: readString(item, 'name', issues, { required: true, max: 100 }),
    description: readString(item, 'description', issues, { max: 500 }),
    type: readString(item, 'type', issues, { required: true, max: 50 }),
    age: readInteger(item, 'age', issues, { min: 0, max: MAX_AGE_MONTHS }),
    speciesId: readString(item, 'speciesId', issues, { max: 100 }),
    locationLatitude: readNumber(item, 'locationLatitude', issues, { min: -90, max: 90 }),
    locationLongitude: readNumber(item, 'locationLongitude', issues, { min: -180, max: 180 }),
    environmentRequirements: readEnvironmentRequirements(item.environmentRequirements, issues),
  };

  const hasLatitude = isPresent(item.locationLatitude);
  const hasLongitude = isPresent(item.locationLongitude);
  if (hasLatitude !== hasLongitude) {
    issues.push({
      field: hasLatitude ? 'locationLongitude' : 'locationLatitude',
      issue: 'Latitude and longitude must be sent together',
    });
  }

  return plant;
};

export const validateCreateCrop = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const dto = {
    name: readString(data, 'name', issues, { required: true, max: 100 }),
    description: readString(data, 'description', issues, { max: 500 }),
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
  };

  throwIfInvalid(issues);
  return dto;
};

export const validateUpdateCrop = (body) => {
  const data = ensureObject(body);
  const issues = [];

  rejectUnknownFields(data, UPDATE_FIELDS, issues);

  const candidate = {
    name: readString(data, 'name', issues, { max: 100 }),
    description: readNullableString(data, 'description', issues, { max: 500 }),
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

export const validateCropLocation = (body) => {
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
  };

  throwIfInvalid(issues);
  return location;
};

export const validateCropListQuery = (query) => {
  const issues = [];
  const { page, limit } = readPagination(query, issues);

  const result = {
    page,
    limit,
    health: readQueryEnum(query, 'health', issues, HEALTH_LEVELS),
    q: readQueryString(query, 'q', issues, { max: 100 }),
    sort: readSort(query, issues, SORT_FIELDS, DEFAULT_SORT),
  };

  throwIfInvalid(issues);
  return result;
};

export const validateCropPlantsQuery = (query) => {
  const issues = [];
  const { page, limit } = readPagination(query, issues);

  const result = {
    page,
    limit,
    health: readQueryEnum(query, 'health', issues, HEALTH_LEVELS),
    type: readQueryString(query, 'type', issues, { max: 50 }),
    sort: DEFAULT_SORT,
  };

  throwIfInvalid(issues);
  return result;
};

export const validateDeleteQuery = (query) => {
  const raw = query.deletePlants;
  if (raw === undefined) {
    return { deletePlants: false };
  }
  if (raw !== 'true' && raw !== 'false') {
    throw validationError([{ field: 'deletePlants', issue: 'Must be true or false' }]);
  }
  return { deletePlants: raw === 'true' };
};

export const validateAddPlants = (body) => {
  const data = ensureObject(body);
  const items = data.plants;

  if (!Array.isArray(items) || items.length < 1 || items.length > MAX_PLANTS_PER_REQUEST) {
    throw validationError([
      { field: 'plants', issue: `Must be an array with 1 to ${MAX_PLANTS_PER_REQUEST} items` },
    ]);
  }

  const issues = [];
  const plants = items.map((item, index) => {
    const itemIssues = [];
    const plant = validatePlantItem(item, itemIssues);
    for (const { field, issue } of itemIssues) {
      issues.push({ field: `plants[${index}]${field ? `.${field}` : ''}`, issue });
    }
    return plant;
  });

  throwIfInvalid(issues);
  return plants;
};

export const validateShare = (body) => {
  const data = ensureObject(body);
  const issues = [];

  const usernameEmail = readIdentifier(data, 'usernameEmail', issues);

  throwIfInvalid(issues);
  return { usernameEmail };
};
