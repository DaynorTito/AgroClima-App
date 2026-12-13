import { Op, UniqueConstraintError, literal } from 'sequelize';
import { AppError } from '../errors/AppError.js';
import { HEALTH_LEVELS } from '../constants/healthLevels.js';

const HEALTH_RANK_SQL = `(SELECT COALESCE(MAX(FIELD(p.health, ${HEALTH_LEVELS.map((level) => `'${level}'`).join(', ')})), 1) FROM plants AS p WHERE p.crop_id = Crop.id)`;
const PLANT_COUNT_SQL = '(SELECT COUNT(*) FROM plants AS p WHERE p.crop_id = Crop.id)';
const THUMBNAIL_SQL =
  '(SELECT photo.url FROM crop_photos AS photo WHERE photo.crop_id = Crop.id ORDER BY photo.uploaded_at ASC, photo.id ASC LIMIT 1)';

const SORT_ATTRIBUTES = {
  name: 'name',
  createdAt: 'createdAt',
  lastUpdated: 'updatedAt',
};

const UPDATABLE_FIELDS = ['name', 'description'];

const toPlain = (instance) => (instance ? instance.get({ plain: true }) : null);

const escapeLike = (value) => value.replace(/[\\%_]/g, '\\$&');

const duplicateName = () =>
  new AppError(409, 'ALREADY_EXISTS', 'A crop with this name already exists');

export const createCropRepository = ({ sequelize, Crop, CropMember, CropPhoto, Plant }) => ({
  async create(data) {
    try {
      return toPlain(await Crop.create(data));
    } catch (error) {
      if (error instanceof UniqueConstraintError) {
        throw duplicateName();
      }
      throw error;
    }
  },

  async findById(id) {
    return toPlain(await Crop.findByPk(id));
  },

  async findDetail(id) {
    const crop = await Crop.findByPk(id, {
      attributes: { include: [[literal(HEALTH_RANK_SQL), 'healthRank']] },
    });
    if (!crop) {
      return null;
    }
    const [plants, members, photos] = await Promise.all([
      Plant.findAll({
        where: { cropId: id },
        attributes: ['id'],
        order: [
          ['createdAt', 'ASC'],
          ['id', 'ASC'],
        ],
      }),
      CropMember.findAll({
        where: { cropId: id },
        attributes: ['userId'],
        order: [['sharedAt', 'ASC']],
      }),
      CropPhoto.findAll({
        where: { cropId: id },
        order: [
          ['uploadedAt', 'ASC'],
          ['id', 'ASC'],
        ],
      }),
    ]);
    return {
      ...toPlain(crop),
      plantIds: plants.map((plant) => plant.id),
      memberIds: members.map((member) => member.userId),
      photos: photos.map(toPlain),
    };
  },

  async findPlantsForClimateAlerts(cropId) {
    const plants = await Plant.findAll({
      where: { cropId },
      attributes: ['id', 'name', 'locationLatitude', 'locationLongitude', 'environmentRequirements'],
    });
    return plants.map(toPlain);
  },

  async list({ userId, health, q, sort, page, limit }) {
    const memberships = await CropMember.findAll({ where: { userId }, attributes: ['cropId'] });
    const memberCropIds = memberships.map((membership) => membership.cropId);

    const access =
      memberCropIds.length > 0
        ? { [Op.or]: [{ ownerId: userId }, { id: { [Op.in]: memberCropIds } }] }
        : { ownerId: userId };

    const conditions = [access];
    if (health) {
      conditions.push(literal(`${HEALTH_RANK_SQL} = ${HEALTH_LEVELS.indexOf(health) + 1}`));
    }
    if (q) {
      conditions.push({ name: { [Op.like]: `%${escapeLike(q)}%` } });
    }

    const { rows, count } = await Crop.findAndCountAll({
      attributes: {
        include: [
          [literal(PLANT_COUNT_SQL), 'plantCount'],
          [literal(HEALTH_RANK_SQL), 'healthRank'],
          [literal(THUMBNAIL_SQL), 'thumbnailUrl'],
        ],
      },
      where: { [Op.and]: conditions },
      order: [
        [SORT_ATTRIBUTES[sort.field], sort.direction],
        ['id', 'ASC'],
      ],
      limit,
      offset: (page - 1) * limit,
    });

    return { crops: rows.map(toPlain), total: count };
  },

  async update(id, fields) {
    const values = Object.fromEntries(
      Object.entries(fields).filter(([key]) => UPDATABLE_FIELDS.includes(key)),
    );
    if (Object.keys(values).length === 0) {
      return;
    }
    try {
      await Crop.update(values, { where: { id } });
    } catch (error) {
      if (error instanceof UniqueConstraintError) {
        throw duplicateName();
      }
      throw error;
    }
  },

  async updateLocation(id, locationLatitude, locationLongitude) {
    await Crop.update({ locationLatitude, locationLongitude }, { where: { id } });
  },

  async listPhotos(cropId) {
    const photos = await CropPhoto.findAll({
      where: { cropId },
      order: [
        ['uploadedAt', 'ASC'],
        ['id', 'ASC'],
      ],
    });
    return photos.map(toPlain);
  },

  async countPhotos(cropId) {
    return CropPhoto.count({ where: { cropId } });
  },

  async createPhotos(photos) {
    return (await CropPhoto.bulkCreate(photos)).map(toPlain);
  },

  async findPhoto(cropId, photoId) {
    return toPlain(await CropPhoto.findOne({ where: { cropId, id: photoId } }));
  },

  async deletePhotoById(photoId) {
    await CropPhoto.destroy({ where: { id: photoId } });
  },

  async deleteById(id, { deletePlants }) {
    await sequelize.transaction(async (transaction) => {
      if (deletePlants) {
        await Plant.destroy({ where: { cropId: id }, transaction });
      }
      await Crop.destroy({ where: { id }, transaction });
    });
  },

  async isMember(cropId, userId) {
    return (await CropMember.count({ where: { cropId, userId } })) > 0;
  },

  async addMember(cropId, userId) {
    try {
      await CropMember.create({ cropId, userId });
    } catch (error) {
      if (error instanceof UniqueConstraintError) {
        throw new AppError(409, 'ALREADY_EXISTS', 'Crop already shared with this user');
      }
      throw error;
    }
  },

  async removeMember(cropId, userId) {
    return CropMember.destroy({ where: { cropId, userId } });
  },

  async listAccessibleIds(userId) {
    const [owned, memberships] = await Promise.all([
      Crop.findAll({ where: { ownerId: userId }, attributes: ['id'] }),
      CropMember.findAll({ where: { userId }, attributes: ['cropId'] }),
    ]);
    return [...owned.map((crop) => crop.id), ...memberships.map((membership) => membership.cropId)];
  },
});
