import test from 'node:test';
import assert from 'node:assert/strict';
import { createPlantRepository } from '../src/repositories/plantRepository.js';
import { createPlantService } from '../src/services/plantService.js';
import { toCropPlant } from '../src/presenters/cropPresenter.js';

test('crop plant repository requests the first-photo thumbnail only when requested', async () => {
  let listOptions;
  const repository = createPlantRepository({
    Plant: {
      async findAndCountAll(options) {
        listOptions = options;
        return { rows: [], count: 0 };
      },
    },
    PlantPhoto: {},
    Species: {},
  });

  await repository.list({
    userId: 'user-id',
    accessibleCropIds: ['crop-id'],
    cropId: 'crop-id',
    sort: { field: 'lastUpdated', direction: 'DESC' },
    page: 1,
    limit: 20,
    includeThumbnail: true,
  });

  assert.equal(listOptions.attributes.include[0][1], 'thumbnailUrl');
  assert.equal(listOptions.attributes.include.length, 1);
});

test('crop plant service enables thumbnail selection for the crop plants route', async () => {
  let listArguments;
  const service = createPlantService({
    plantRepository: {
      async list(arguments_) {
        listArguments = arguments_;
        return { plants: [], total: 0 };
      },
    },
  });

  await service.listByCrop(
    'user-id',
    'crop-id',
    { page: 1, limit: 20 },
  );

  assert.equal(listArguments.includeThumbnail, true);
});

test('crop plant presenter returns a nullable thumbnail URL', () => {
  const plant = {
    id: 'plant-id',
    name: 'Tomato',
    description: null,
    type: 'Herbal',
    age: null,
    locationLatitude: 1,
    locationLongitude: 2,
    health: 'Healthy',
    cropId: 'crop-id',
    speciesId: null,
    species: null,
    thumbnailUrl: 'https://images.example/first.jpg',
    environmentRequirements: null,
    createdAt: new Date('2026-12-10T12:00:00.000Z'),
    updatedAt: new Date('2026-12-10T12:00:00.000Z'),
  };

  assert.equal(toCropPlant(plant).thumbnailUrl, plant.thumbnailUrl);
  assert.equal(toCropPlant({ ...plant, thumbnailUrl: null }).thumbnailUrl, null);
});
