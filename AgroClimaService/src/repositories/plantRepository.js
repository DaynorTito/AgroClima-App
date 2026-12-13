import { Op, literal } from 'sequelize';

const PLANT_THUMBNAIL_SQL =
  '(SELECT photo.url FROM plant_photos AS photo WHERE photo.plant_id = Plant.id ORDER BY photo.uploaded_at ASC, photo.id ASC LIMIT 1)';

const SORT_ATTRIBUTES = {
  name: 'name',
  age: 'age',
  createdAt: 'createdAt',
  lastUpdated: 'updatedAt',
};

const UPDATABLE_FIELDS = [
  'name',
  'description',
  'type',
  'age',
  'locationLatitude',
  'locationLongitude',
  'cropId',
  'speciesId',
  'environmentRequirements',
  'environmentRequirementsSource',
  'health',
  'inheritsCropLocation',
];

const toPlain = (instance) => (instance ? instance.get({ plain: true }) : null);

const escapeLike = (value) => value.replace(/[\\%_]/g, '\\$&');

export const createPlantRepository = ({ Plant, PlantPhoto, Species }) => ({
  async create(data) {
    return toPlain(await Plant.create(data));
  },

  async findById(id) {
    return toPlain(
      await Plant.findByPk(id, {
        include: [{ model: Species, as: 'species', required: false }],
      }),
    );
  },

  async list({
    userId,
    accessibleCropIds,
    cropId,
    type,
    health,
    q,
    sort,
    page,
    limit,
    includeThumbnail = false,
  }) {
    const access =
      accessibleCropIds.length > 0
        ? { [Op.or]: [{ createdBy: userId }, { cropId: { [Op.in]: accessibleCropIds } }] }
        : { createdBy: userId };

    const conditions = [access];
    if (cropId) {
      conditions.push({ cropId });
    }
    if (type) {
      conditions.push({ type });
    }
    if (health) {
      conditions.push({ health });
    }
    if (q) {
      conditions.push({ name: { [Op.like]: `%${escapeLike(q)}%` } });
    }

    const options = {
      where: { [Op.and]: conditions },
      include: [{ model: Species, as: 'species', required: false }],
      order: [
        [SORT_ATTRIBUTES[sort.field], sort.direction],
        ['id', 'ASC'],
      ],
      limit,
      offset: (page - 1) * limit,
    };
    if (includeThumbnail) {
      options.attributes = {
        include: [[literal(PLANT_THUMBNAIL_SQL), 'thumbnailUrl']],
      };
    }

    const { rows, count } = await Plant.findAndCountAll(options);

    return { plants: rows.map(toPlain), total: count };
  },

  async update(id, fields) {
    const values = Object.fromEntries(
      Object.entries(fields).filter(([key]) => UPDATABLE_FIELDS.includes(key)),
    );
    if (Object.keys(values).length === 0) {
      return;
    }
    await Plant.update(values, { where: { id } });
  },

  async deleteById(id) {
    return Plant.destroy({ where: { id } });
  },

  async listPhotos(plantId) {
    const photos = await PlantPhoto.findAll({
      where: { plantId },
      order: [
        ['uploadedAt', 'ASC'],
        ['id', 'ASC'],
      ],
    });
    return photos.map(toPlain);
  },

  async countPhotos(plantId) {
    return PlantPhoto.count({ where: { plantId } });
  },

  async findPhoto(plantId, photoId) {
    return toPlain(await PlantPhoto.findOne({ where: { id: photoId, plantId } }));
  },

  async createPhotos(rows) {
    const photos = await PlantPhoto.bulkCreate(rows);
    return photos.map(toPlain);
  },

  async deletePhotoById(id) {
    await PlantPhoto.destroy({ where: { id } });
  },

    async createMany(rows) {
    const plants = await Plant.bulkCreate(rows);
    return plants.map(toPlain);
  },

  async updateInheritedLocation(cropId, locationLatitude, locationLongitude) {
    await Plant.update(
      { locationLatitude, locationLongitude },
      { where: { cropId, inheritsCropLocation: true } },
    );
  },

  async listPhotosByCrop(cropId) {
    const plants = await Plant.findAll({ where: { cropId }, attributes: ['id'] });
    if (plants.length === 0) {
      return [];
    }
    const photos = await PlantPhoto.findAll({
      where: { plantId: { [Op.in]: plants.map((plant) => plant.id) } },
    });
    return photos.map(toPlain);
  },
});
