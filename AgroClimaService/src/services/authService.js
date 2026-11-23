import { randomUUID } from 'node:crypto';
import { AppError } from '../errors/AppError.js';
import { hashPassword, verifyPassword } from '../utils/password.js';

export const createAuthService = ({ userRepository, tokenService }) => {
  let dummyHash;
  const getDummyHash = async () => (dummyHash ??= await hashPassword(randomUUID()));

  return {
    async login({ usernameEmail, password }) {
      const user = await userRepository.findByUsernameEmail(usernameEmail);
      const hash = user ? user.passwordHash : await getDummyHash();
      const passwordMatches = await verifyPassword(hash, password);

      if (!user || !passwordMatches) {
        throw new AppError(401, 'INVALID_CREDENTIALS', 'Invalid credentials');
      }

      return { user, token: tokenService.sign(user.id) };
    },
  };
};
