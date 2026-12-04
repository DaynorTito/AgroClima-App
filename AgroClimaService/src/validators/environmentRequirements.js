const LIMITS = {
  temperatureMinC: { min: -100, max: 70 },
  temperatureMaxC: { min: -100, max: 70 },
  humidityMinPercent: { min: 0, max: 100 },
  humidityMaxPercent: { min: 0, max: 100 },
  precipitationMinMm: { min: 0, max: 1000 },
  precipitationMaxMm: { min: 0, max: 1000 },
};

const RANGE_PAIRS = [
  ['temperatureMinC', 'temperatureMaxC'],
  ['humidityMinPercent', 'humidityMaxPercent'],
  ['precipitationMinMm', 'precipitationMaxMm'],
];

export const readEnvironmentRequirements = (value, issues) => {
  if (value === undefined || value === null) {
    return value;
  }
  if (typeof value !== 'object' || Array.isArray(value)) {
    issues.push({ field: 'environmentRequirements', issue: 'Must be a JSON object or null' });
    return undefined;
  }

  const requirements = {};
  for (const [field, { min, max }] of Object.entries(LIMITS)) {
    if (!Object.hasOwn(value, field)) {
      continue;
    }
    const number = value[field];
    if (typeof number !== 'number' || !Number.isFinite(number)) {
      issues.push({ field: `environmentRequirements.${field}`, issue: 'Must be a number' });
      continue;
    }
    if (number < min || number > max) {
      issues.push({ field: `environmentRequirements.${field}`, issue: `Must be between ${min} and ${max}` });
      continue;
    }
    requirements[field] = number;
  }

  for (const field of Object.keys(value)) {
    if (!Object.hasOwn(LIMITS, field)) {
      issues.push({ field: `environmentRequirements.${field}`, issue: 'Field not allowed here' });
    }
  }

  if (Object.keys(value).length === 0) {
    issues.push({ field: 'environmentRequirements', issue: 'At least one limit is required' });
  }

  for (const [minimum, maximum] of RANGE_PAIRS) {
    if (requirements[minimum] !== undefined && requirements[maximum] !== undefined && requirements[minimum] > requirements[maximum]) {
      issues.push({ field: `environmentRequirements.${minimum}`, issue: `Must be less than or equal to ${maximum}` });
    }
  }

  return requirements;
};
