import { UniqueConstraintError } from 'sequelize';
import { AppError } from '../errors/AppError.js';

const PROFILE_FIELDS = ['firstName', 'lastName', 'city', 'country'];
const PREFERENCE_FIELDS = ['alerts', 'notifyOnImprovement', 'notifyOnWorsening', 'minUrgency'];

const toPlain = (instance) => (instance ? instance.get({ plain: true }) : null);

const pick = (source, keys) =>
  Object.fromEntries(keys.filter((key) => source[key] !== undefined).map((key) => [key, source[key]]));

export const createUserRepository = ({ User }) => ({
  async create(user) {
    try {
      await User.create({
        ...user,
        city: user.city ?? null,
        country: user.country ?? null,
      });
    } catch (error) {
      if (error instanceof UniqueConstraintError) {
        throw new AppError(409, 'ALREADY_EXISTS', 'Username or email already registered');
      }
      throw error;
    }
  },

  async findById(id) {
    return toPlain(await User.findByPk(id));
  },

  async findByUsernameEmail(usernameEmail) {
    return toPlain(await User.findOne({ where: { usernameEmail } }));
  },

  async updateProfile(id, fields) {
    const values = pick(fields, PROFILE_FIELDS);
    if (Object.keys(values).length === 0) {
      return;
    }
    await User.update(values, { where: { id } });
  },

  async updatePasswordHash(id, passwordHash) {
    await User.update({ passwordHash }, { where: { id } });
  },

  async updateLocation(id, { locationLatitude, locationLongitude, city, country }) {
    await User.update(
      {
        locationLatitude,
        locationLongitude,
        city: city ?? null,
        country: country ?? null,
      },
      { where: { id } },
    );
  },

  async updatePreferences(id, fields) {
    const values = pick(fields, PREFERENCE_FIELDS);
    if (Object.keys(values).length === 0) {
      return;
    }
    await User.update(values, { where: { id } });
  },

  async deleteById(id) {
    return User.destroy({ where: { id } });
  },
});
