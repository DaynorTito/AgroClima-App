import test from 'node:test';
import assert from 'node:assert/strict';
import { createCropService } from '../src/services/cropService.js';
import { createCropController } from '../src/controllers/cropController.js';
import { toCropDetail, toCropSummary } from '../src/presenters/cropPresenter.js';

const CROP_ID = '123e4567-e89b-12d3-a456-426614174000';
const PHOTO_ID = '123e4567-e89b-12d3-a456-426614174001';
const OWNER_ID = 'owner-id';
const PHOTO = {
  id: PHOTO_ID,
  cropId: CROP_ID,
  url: 'https://images.example/photo.jpg',
  publicId: 'crop/photo',
  uploadedAt: new Date('2026-12-10T12:00:00.000Z'),
};

const createHarness = (overrides = {}) => {
  const calls = {
    uploaded: [],
    discarded: [],
    created: [],
    deleted: [],
  };
  const crop = { id: CROP_ID, ownerId: OWNER_ID, name: 'Garden' };
  const cropRepository = {
    async findById() {
      return crop;
    },
    async isMember() {
      return false;
    },
    async countPhotos() {
      return 0;
    },
    async createPhotos(photos) {
      calls.created.push(...photos);
      return photos.map((photo) => ({ ...photo, uploadedAt: PHOTO.uploadedAt }));
    },
    async listPhotos() {
      return [PHOTO];
    },
    async findPhoto() {
      return PHOTO;
    },
    async deletePhotoById(photoId) {
      calls.deleted.push(photoId);
    },
    async deleteById() {},
    ...overrides.cropRepository,
  };
  const plantService = {
    async uploadPhotoFiles(files) {
      calls.uploaded.push(...files);
      return files.map((_, index) => ({
        url: `https://images.example/${index}.jpg`,
        publicId: `crop/${index}`,
      }));
    },
    async discardPhotos(photos) {
      calls.discarded.push(...photos);
    },
    async listPhotosOfCrop() {
      return [];
    },
    ...overrides.plantService,
  };
  const service = createCropService({
    cropRepository,
    userRepository: {},
    plantService,
    forecastService: {},
    climateAlertService: {},
    alertGateway: {},
  });
  return { calls, cropRepository, plantService, service };
};

test('crop photo upload persists provider URLs and uses owner access', async () => {
  const { calls, service } = createHarness();
  const files = [{ originalname: 'one.jpg' }, { originalname: 'two.jpg' }];

  const photos = await service.uploadPhotos(OWNER_ID, CROP_ID, files);

  assert.deepEqual(calls.uploaded, files);
  assert.equal(calls.created.length, 2);
  assert.equal(calls.created[0].cropId, CROP_ID);
  assert.equal(photos[0].publicId, 'crop/0');
});

test('crop photo upload rejects members and enforces the total limit before storage', async () => {
  const memberHarness = createHarness({
    cropRepository: { async isMember() { return true; } },
  });
  await assert.rejects(
    memberHarness.service.uploadPhotos('member-id', CROP_ID, [{ originalname: 'one.jpg' }]),
    (error) => error.status === 403 && error.code === 'FORBIDDEN',
  );
  assert.deepEqual(memberHarness.calls.uploaded, []);

  const limitHarness = createHarness({
    cropRepository: { async countPhotos() { return 19; } },
  });
  await assert.rejects(
    limitHarness.service.uploadPhotos(OWNER_ID, CROP_ID, [
      { originalname: 'one.jpg' },
      { originalname: 'two.jpg' },
    ]),
    (error) => error.status === 422 && error.code === 'BUSINESS_RULE_VIOLATION',
  );
  assert.deepEqual(limitHarness.calls.uploaded, []);
});

test('crop photo deletion removes its database row and provider object', async () => {
  const { calls, service } = createHarness();

  await service.deletePhoto(OWNER_ID, CROP_ID, PHOTO_ID);

  assert.deepEqual(calls.deleted, [PHOTO_ID]);
  assert.deepEqual(calls.discarded, [PHOTO]);
});

test('deleting a crop removes crop photos even when plants are retained', async () => {
  const { calls, service } = createHarness();

  await service.remove(OWNER_ID, CROP_ID, { deletePlants: false });

  assert.deepEqual(calls.discarded, [PHOTO]);
});

test('crop presenters expose shared photo timestamps and thumbnail URLs', () => {
  const createdAt = new Date('2026-12-10T12:00:00.000Z');
  const crop = {
    ...PHOTO,
    ownerId: OWNER_ID,
    createdAt,
    updatedAt: createdAt,
    healthRank: 1,
    plantCount: 0,
    thumbnailUrl: PHOTO.url,
    plantIds: [],
    memberIds: [],
    photos: [PHOTO],
  };

  assert.equal(toCropSummary(crop, OWNER_ID).thumbnailUrl, PHOTO.url);
  assert.equal(toCropSummary(crop, OWNER_ID).createdAt, createdAt.toISOString());
  assert.equal(toCropDetail({ crop, activeAlerts: 0 }).photos[0].createdAt, createdAt.toISOString());
});

test('crop photo controller returns the shared photo envelope', async () => {
  const controller = createCropController({
    cropService: {
      async uploadPhotos() {
        return [PHOTO];
      },
    },
  });
  let statusCode;
  let body;
  await controller.uploadPhotos(
    { user: { id: OWNER_ID }, params: { cropId: CROP_ID }, files: [{}] },
    {
      status(value) {
        statusCode = value;
        return this;
      },
      json(value) {
        body = value;
      },
    },
  );

  assert.equal(statusCode, 201);
  assert.deepEqual(body.photos, [{
    id: PHOTO_ID,
    url: PHOTO.url,
    createdAt: PHOTO.uploadedAt.toISOString(),
  }]);
});
