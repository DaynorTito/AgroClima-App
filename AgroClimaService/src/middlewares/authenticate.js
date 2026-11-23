import { AppError } from '../errors/AppError.js';

const unauthorized = () => new AppError(401, 'UNAUTHORIZED', 'Missing, invalid or expired token');

export const createAuthenticate = ({ tokenService, userRepository }) => async (req, res, next) => {
  const [scheme, token] = (req.headers.authorization ?? '').split(' ');
  if (scheme !== 'Bearer' || !token) {
    throw unauthorized();
  }

  let payload;
  try {
    payload = tokenService.verify(token);
  } catch {
    throw unauthorized();
  }

  const user = await userRepository.findById(payload.sub);
  if (!user) {
    throw unauthorized();
  }

  req.user = user;
  next();
};
