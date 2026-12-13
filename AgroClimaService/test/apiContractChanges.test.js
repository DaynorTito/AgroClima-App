import test from 'node:test';
import assert from 'node:assert/strict';
import { createCropController } from '../src/controllers/cropController.js';
import { createCropService } from '../src/services/cropService.js';
import { toCropDetail } from '../src/presenters/cropPresenter.js';
import { toCropPlantCreated } from '../src/presenters/plantPresenter.js';
import { createPlantService } from '../src/services/plantService.js';
import { validateAddPlants, validateUpdateCrop } from '../src/validators/cropValidator.js';
import { validateUpdatePlant, validateCreatePlant } from '../src/validators/plantValidator.js';
import {
  validatePreferencesPatch,
  validateProfileUpdate,
} from '../src/validators/userValidator.js';
import { createUserRepository } from '../src/repositories/userRepository.js';
import { createUserController } from '../src/controllers/userController.js';
import { createUserRoutes } from '../src/routes/userRoutes.js';

test('PATCH optional text fields distinguish null from omission', () => {
  assert.deepEqual(validateProfileUpdate({ city: null, country: 'Bolivia' }), {
    city: null,
    country: 'Bolivia',
  });
  assert.deepEqual(validateUpdateCrop({ description: null }), { description: null });
  assert.deepEqual(validateUpdateCrop({ name: 'New name' }), { name: 'New name' });
  assert.deepEqual(validateUpdatePlant({ description: null }), { description: null });
  assert.deepEqual(validateUpdatePlant({ type: 'Herbal' }), { type: 'Herbal' });
});

test('required create fields still reject null', () => {
  assert.throws(
    () => validateCreatePlant({
      name: null,
      type: 'Herbal',
      locationLatitude: 1,
      locationLongitude: 2,
    }),
    (error) => error.status === 400 &&
      error.details.some(({ field }) => field === 'name'),
  );
});

test('alert preference PATCH updates only supplied fields and rejects invalid bodies', async () => {
  assert.deepEqual(validatePreferencesPatch({ alerts: false }), { alerts: false });
  assert.deepEqual(
    validatePreferencesPatch({ minUrgency: 'high', notifyOnWorsening: false }),
    { notifyOnWorsening: false, minUrgency: 'high' },
  );
  assert.throws(() => validatePreferencesPatch({}), (error) => error.status === 400);
  assert.throws(
    () => validatePreferencesPatch({ alerts: true, unexpected: true }),
    (error) => error.status === 400 &&
      error.details.some(({ field }) => field === 'unexpected'),
  );
  assert.throws(
    () => validatePreferencesPatch({ alerts: null }),
    (error) => error.status === 400 &&
      error.details.some(({ field }) => field === 'alerts'),
  );
  assert.throws(
    () => validateProfileUpdate({ alerts: false }),
    (error) => error.status === 400 &&
      error.details.some(({ field }) => field === 'alerts'),
  );

  const updates = [];
  const repository = createUserRepository({
    User: {
      async update(values, options) {
        updates.push({ values, options });
      },
    },
  });
  await repository.updatePreferences('user-id', { alerts: false });

  assert.deepEqual(updates, [{
    values: { alerts: false },
    options: { where: { id: 'user-id' } },
  }]);

  const updatedUser = {
    alerts: false,
    notifyOnImprovement: false,
    notifyOnWorsening: true,
    minUrgency: 'medium',
  };
  let updatedFields;
  let responseBody;
  const userController = createUserController({
    userService: {
      async updatePreferences(userId, fields) {
        assert.equal(userId, 'user-id');
        updatedFields = fields;
        return updatedUser;
      },
    },
  });
  await userController.patchPreferences(
    { user: { id: 'user-id' }, body: { alerts: false } },
    { json(value) { responseBody = value; } },
  );
  assert.deepEqual(updatedFields, { alerts: false });
  assert.deepEqual(responseBody.preferences, updatedUser);

  const router = createUserRoutes({
    userController: new Proxy({}, { get: () => () => {} }),
    authenticate: (_req, _res, next) => next(),
  });
  const hasPatchRoute = router.stack.some(
    ({ route }) =>
      route?.path === '/users/me/alert-preferences' && route.methods.patch === true,
  );
  assert.equal(hasPatchRoute, true);
});

test('created plant presenter returns the photo-linking fields', () => {
  assert.deepEqual(
    toCropPlantCreated({
      id: 'plant-id',
      name: 'Tomato',
      type: 'Herbal',
      health: 'Healthy',
      cropId: 'crop-id',
    }),
    {
      id: 'plant-id',
      name: 'Tomato',
      type: 'Herbal',
      health: 'Healthy',
      cropId: 'crop-id',
    },
  );
});

test('bulk add response includes created plants and all crop plant IDs', async () => {
  const created = [
    { id: 'new-plant', name: 'Tomato', type: 'Herbal', health: 'Healthy', cropId: CROP_ID },
  ];
  const controller = createCropController({
    cropService: {
      async addPlants() {
        return {
          crop: { id: CROP_ID, name: 'Garden', plantIds: ['existing-plant', 'new-plant'] },
          plants: created,
        };
      },
    },
  });
  let statusCode;
  let body;
  const response = {
    status(value) {
      statusCode = value;
      return this;
    },
    json(value) {
      body = value;
      return this;
    },
  };

  await controller.addPlants(
    {
      user: { id: 'user-id' },
      params: { cropId: CROP_ID },
      body: { plants: [{ name: 'Tomato', type: 'Herbal' }] },
    },
    response,
  );

  assert.equal(statusCode, 201);
  assert.deepEqual(body.crop.plants, ['existing-plant', 'new-plant']);
  assert.deepEqual(body.plants, created);
});

test('crop details include the requesting user role', async () => {
  const crop = {
    id: CROP_ID,
    ownerId: 'owner-id',
    name: 'Garden',
    description: null,
    locationLatitude: 1,
    locationLongitude: 2,
    healthRank: 1,
    plantIds: [],
    memberIds: ['member-id'],
    photos: [],
    createdAt: new Date('2026-01-01T00:00:00.000Z'),
    updatedAt: new Date('2026-01-02T00:00:00.000Z'),
  };
  const service = createCropService({
    cropRepository: {
      async findById() {
        return crop;
      },
      async findDetail() {
        return crop;
      },
      async isMember() {
        return true;
      },
      async update() {},
    },
    alertGateway: { async countActive() { return 0; } },
  });

  const memberDetail = await service.get('member-id', CROP_ID);
  const ownerDetail = await service.update('owner-id', CROP_ID, { name: 'Updated garden' });

  assert.equal(toCropDetail(memberDetail).role, 'member');
  assert.equal(toCropDetail(ownerDetail).role, 'owner');
});

test('plants can be created without selecting a species', async () => {
  const input = validateAddPlants({
    plants: [{ name: 'Tomato', type: 'Herbal' }],
  });
  let createdRows;
  const service = createPlantService({
    plantRepository: {
      async createMany(rows) {
        createdRows = rows;
        return rows;
      },
    },
    speciesRepository: {
      async findByIds(ids) {
        assert.deepEqual(ids, []);
        return [];
      },
    },
  });

  await service.createMany({
    userId: 'owner-id',
    crop: { id: CROP_ID, locationLatitude: 1, locationLongitude: 2 },
    plants: input,
  });

  assert.equal(createdRows[0].speciesId, null);
});

test('bulk add reloads the crop IDs after creating plants', async () => {
  const existingCrop = { id: CROP_ID, ownerId: 'owner-id', name: 'Garden' };
  const createdPlant = {
    id: 'new-plant',
    name: 'Tomato',
    type: 'Herbal',
    health: 'Healthy',
    cropId: CROP_ID,
  };
  const service = createCropService({
    cropRepository: {
      async findById() {
        return existingCrop;
      },
      async findDetail() {
        return { ...existingCrop, plantIds: ['existing-plant', 'new-plant'] };
      },
    },
    plantService: {
      async createMany() {
        return [createdPlant];
      },
    },
  });

  const result = await service.addPlants('owner-id', CROP_ID, [{ name: 'Tomato' }]);

  assert.deepEqual(result.crop.plantIds, ['existing-plant', 'new-plant']);
  assert.deepEqual(result.plants, [createdPlant]);
});

const CROP_ID = '123e4567-e89b-12d3-a456-426614174000';
