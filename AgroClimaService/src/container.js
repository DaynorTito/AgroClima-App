import { env } from './config/env.js';
import { sequelize } from './config/database.js';
import { User } from './models/userModel.js';
import { Plant, PlantPhoto } from './models/plantModel.js';
import { Species } from './models/speciesModel.js';
import { Crop, CropMember, CropPhoto } from './models/cropModel.js';
import { createUserRepository } from './repositories/userRepository.js';
import { createPlantRepository } from './repositories/plantRepository.js';
import { createSpeciesRepository } from './repositories/speciesRepository.js';
import { createCropRepository } from './repositories/cropRepository.js';
import { createTokenService } from './utils/tokenService.js';
import { createAuthService } from './services/authService.js';
import { createUserService } from './services/userService.js';
import { createPlantService } from './services/plantService.js';
import { createSpeciesService } from './services/speciesService.js';
import { createCropService } from './services/cropService.js';
import { createForecastService } from './services/forecastService.js';
import { createClimateAlertService } from './services/climateAlertService.js';
import { createOpenMeteoProvider } from './providers/weather/openMeteoProvider.js';
import { createCloudinaryPhotoStorage } from './providers/storage/cloudinaryPhotoStorage.js';
import { createCropAccessGateway } from './gateways/cropAccessGateway.js';
import { createAlertGateway } from './gateways/alertGateway.js';
import { createMemoryCache } from './cache/memoryCache.js';
import { createAuthController } from './controllers/authController.js';
import { createUserController } from './controllers/userController.js';
import { createPlantController } from './controllers/plantController.js';
import { createSpeciesController } from './controllers/speciesController.js';
import { createCropController } from './controllers/cropController.js';
import { createAuthenticate } from './middlewares/authenticate.js';
import { createLoginLimiter } from './middlewares/loginRateLimiter.js';

export const buildContainer = () => {
  const userRepository = createUserRepository({ User });
  const speciesRepository = createSpeciesRepository({ Species });
  const plantRepository = createPlantRepository({ Plant, PlantPhoto, Species });
  const cropRepository = createCropRepository({
    sequelize,
    Crop,
    CropMember,
    CropPhoto,
    Plant,
  });
  const tokenService = createTokenService(env.jwt);

  const { cloudName, apiKey, apiSecret } = env.cloudinary;
  const photoStorage =
    cloudName && apiKey && apiSecret ? createCloudinaryPhotoStorage(env.cloudinary) : null;

  const authService = createAuthService({ userRepository, tokenService });
  const userService = createUserService({ userRepository });
  const forecastService = createForecastService({
    providers: [createOpenMeteoProvider({ timeoutMs: env.weather.timeoutMs })],
    cache: createMemoryCache(),
    cacheTtlMs: env.weather.cacheTtlSeconds * 1000,
  });
  const climateAlertService = createClimateAlertService({ forecastService });
  const plantService = createPlantService({
    plantRepository,
    speciesRepository,
    cropAccess: createCropAccessGateway({ cropRepository }),
    photoStorage,
    climateAlertService,
  });
  const speciesService = createSpeciesService({ speciesRepository });
  const cropService = createCropService({
    cropRepository,
    userRepository,
    plantService,
    forecastService,
    climateAlertService,
    alertGateway: createAlertGateway(),
  });

  return {
    authenticate: createAuthenticate({ tokenService, userRepository }),
    loginLimiter: createLoginLimiter(env.loginRateLimit),
    authController: createAuthController({ authService }),
    userController: createUserController({ userService, forecastService }),
    plantController: createPlantController({ plantService }),
    speciesController: createSpeciesController({ speciesService }),
    cropController: createCropController({ cropService }),
  };
};
