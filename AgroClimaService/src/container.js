import { env } from './config/env.js';
import { User } from './models/userModel.js';
import { createUserRepository } from './repositories/userRepository.js';
import { createTokenService } from './utils/tokenService.js';
import { createAuthService } from './services/authService.js';
import { createUserService } from './services/userService.js';
import { createForecastService } from './services/forecastService.js';
import { createOpenMeteoProvider } from './providers/weather/openMeteoProvider.js';
import { createMemoryCache } from './cache/memoryCache.js';
import { createAuthController } from './controllers/authController.js';
import { createUserController } from './controllers/userController.js';
import { createAuthenticate } from './middlewares/authenticate.js';
import { createLoginLimiter } from './middlewares/loginRateLimiter.js';

export const buildContainer = () => {
  const userRepository = createUserRepository({ User });
  const tokenService = createTokenService(env.jwt);

  const authService = createAuthService({ userRepository, tokenService });
  const userService = createUserService({ userRepository });
  const forecastService = createForecastService({
    providers: [createOpenMeteoProvider({ timeoutMs: env.weather.timeoutMs })],
    cache: createMemoryCache(),
    cacheTtlMs: env.weather.cacheTtlSeconds * 1000,
  });

  return {
    authenticate: createAuthenticate({ tokenService, userRepository }),
    loginLimiter: createLoginLimiter(env.loginRateLimit),
    authController: createAuthController({ authService }),
    userController: createUserController({ userService, forecastService }),
  };
};
