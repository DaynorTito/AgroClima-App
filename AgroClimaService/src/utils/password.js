import argon2 from 'argon2';

export const hashPassword = (password) => argon2.hash(password, { type: argon2.argon2id });

export const verifyPassword = async (hash, password) => {
  try {
    return await argon2.verify(hash, password);
  } catch {
    return false;
  }
};
