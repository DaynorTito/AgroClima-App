import jwt from 'jsonwebtoken';

export const createTokenService = ({ secret, expiresIn }) => ({
  sign: (userId) => jwt.sign({}, secret, { subject: userId, expiresIn, algorithm: 'HS256' }),
  verify: (token) => jwt.verify(token, secret, { algorithms: ['HS256'] }),
});
