import { randomUUID } from 'node:crypto';
import { AppError } from '../errors/AppError.js';
import { hashPassword, verifyPassword } from '../utils/password.js';

export const createUserService = ({ userRepository }) => {
  const getExisting = async (id) => {
    const user = await userRepository.findById(id);
    if (!user) {
      throw new AppError(404, 'NOT_FOUND', 'User not found');
    }
    return user;
  };

  return {
    async register(dto) {
      const { password, ...data } = dto;

      if (await userRepository.findByUsernameEmail(data.usernameEmail)) {
        throw new AppError(409, 'ALREADY_EXISTS', 'Username or email already registered');
      }

      const user = {
        id: randomUUID(),
        ...data,
        passwordHash: await hashPassword(password),
      };
      await userRepository.create(user);
      return user;
    },

    async updateProfile(userId, fields) {
      await userRepository.updateProfile(userId, fields);
      return getExisting(userId);
    },

    async changePassword(userId, { currentPassword, newPassword }) {
      const user = await getExisting(userId);

      if (!(await verifyPassword(user.passwordHash, currentPassword))) {
        throw new AppError(401, 'INVALID_CREDENTIALS', 'Current password is incorrect');
      }
      if (currentPassword === newPassword) {
        throw new AppError(
          422,
          'BUSINESS_RULE_VIOLATION',
          'New password must differ from the current password',
        );
      }

      await userRepository.updatePasswordHash(userId, await hashPassword(newPassword));
      return user;
    },

    async changeLocation(userId, location) {
      await userRepository.updateLocation(userId, location);
      return getExisting(userId);
    },

    async updatePreferences(userId, preferences) {
      await userRepository.updatePreferences(userId, preferences);
      return getExisting(userId);
    },

    async deleteAccount(userId) {
      const affectedRows = await userRepository.deleteById(userId);
      if (!affectedRows) {
        throw new AppError(404, 'NOT_FOUND', 'User not found');
      }
    },
  };
};
