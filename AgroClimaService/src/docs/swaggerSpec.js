const json = (schema) => ({ 'application/json': { schema } });
const response = (description, schema) => ({ description, ...(schema ? { content: json(schema) } : {}) });
const body = (schema) => ({ required: true, content: json(schema) });
const ref = (name) => ({ $ref: `#/components/schemas/${name}` });
const errorResponses = {
  400: { $ref: '#/components/responses/ValidationError' },
  401: { $ref: '#/components/responses/Unauthorized' },
};
const auth = [{ bearerAuth: [] }];
const forecastParameters = [
  { name: 'range', in: 'query', schema: { type: 'string', enum: ['day', 'week'] }, description: 'Alias compatible: day=1, week=7. No se puede combinar con days.' },
  { name: 'days', in: 'query', schema: { type: 'integer', minimum: 1, maximum: 16 }, description: 'Días de pronóstico Open-Meteo (máximo 16). No se puede combinar con range.' },
];

export const swaggerSpec = {
  openapi: '3.0.3',
  info: {
    title: 'AgroClima Service API',
    version: '1.0.0',
    description: 'API de autenticacion, usuarios, preferencias, pronostico, catalogo de especies, plantas y cultivos.',
  },
  servers: [{ url: '/api/v1', description: 'API version 1' }],
  tags: [
    { name: 'Auth', description: 'Inicio de sesion' },
    { name: 'Users', description: 'Registro y gestion de la cuenta autenticada' },
    { name: 'Species', description: 'Local species catalog' },
    { name: 'Plants', description: 'Gestion de plantas y fotografias' },
    { name: 'Crops', description: 'Gestion de cultivos, plantas asociadas y miembros' },
  ],
  paths: {
    '/species/search': {
      get: {
        tags: ['Species'], summary: 'Search species', operationId: 'searchSpecies', security: auth,
        parameters: [
          { name: 'q', in: 'query', required: true, schema: { type: 'string', minLength: 2, maxLength: 100 }, description: 'Searches common names, aliases, and scientific names without case or accent sensitivity.' },
          { name: 'page', in: 'query', schema: { type: 'integer', minimum: 1, default: 1 } },
          { name: 'limit', in: 'query', schema: { type: 'integer', minimum: 1, maximum: 100, default: 20 } },
        ],
        responses: { 200: response('Species and pagination', ref('SpeciesSearchResponse')), ...errorResponses },
      },
    },
    '/auth/login': {
      post: {
        tags: ['Auth'], summary: 'Iniciar sesion', operationId: 'login',
        requestBody: body(ref('LoginRequest')),
        responses: {
          200: response('Inicio de sesion correcto', ref('LoginResponse')),
          ...errorResponses,
          429: response('Limite de intentos de inicio de sesion alcanzado'),
        },
      },
    },
    '/users': {
      post: {
        tags: ['Users'], summary: 'Registrar usuario', operationId: 'registerUser',
        requestBody: body(ref('RegistrationRequest')),
        responses: {
          201: response('Usuario creado', ref('IdentityResponse')),
          400: errorResponses[400],
          409: response('El correo ya esta registrado'),
        },
      },
    },
    '/users/me': {
      get: {
        tags: ['Users'], summary: 'Obtener perfil', operationId: 'getMyProfile', security: auth,
        responses: { 200: response('Perfil del usuario', ref('ProfileResponse')), 401: errorResponses[401] },
      },
      patch: {
        tags: ['Users'], summary: 'Actualizar perfil', operationId: 'updateMyProfile', security: auth,
        requestBody: body(ref('ProfileUpdateRequest')),
        responses: { 200: response('Perfil actualizado', ref('ProfileResponse')), ...errorResponses },
      },
      delete: {
        tags: ['Users'], summary: 'Eliminar cuenta', operationId: 'deleteMyAccount', security: auth,
        responses: { 204: response('Cuenta eliminada'), 401: errorResponses[401] },
      },
    },
    '/users/me/password': {
      put: {
        tags: ['Users'], summary: 'Cambiar contrasena', operationId: 'changeMyPassword', security: auth,
        requestBody: body(ref('PasswordChangeRequest')),
        responses: { 200: response('Contrasena actualizada', ref('IdentityResponse')), ...errorResponses },
      },
    },
    '/users/me/location': {
      put: {
        tags: ['Users'], summary: 'Actualizar ubicacion', operationId: 'updateMyLocation', security: auth,
        requestBody: body(ref('LocationRequest')),
        responses: { 200: response('Ubicacion actualizada', ref('LocationResponse')), ...errorResponses },
      },
    },
    '/users/me/forecast': {
      get: {
        tags: ['Users'], summary: 'Obtener pronostico de la ubicacion', operationId: 'getMyForecast', security: auth,
        parameters: forecastParameters,
        responses: {
          200: response('Pronostico meteorologico', ref('ForecastResponse')),
          ...errorResponses,
          503: response('Pronostico no disponible'),
        },
      },
    },
    '/users/me/alert-preferences': {
      get: {
        tags: ['Users'], summary: 'Obtener preferencias de alertas', operationId: 'getAlertPreferences', security: auth,
        responses: { 200: response('Preferencias actuales', ref('PreferencesResponse')), 401: errorResponses[401] },
      },
      put: {
        tags: ['Users'], summary: 'Actualizar preferencias de alertas', operationId: 'updateAlertPreferences', security: auth,
        requestBody: body(ref('PreferencesRequest')),
        responses: { 200: response('Preferencias actualizadas', ref('PreferencesResponse')), ...errorResponses },
      },
      patch: {
        tags: ['Users'], summary: 'Partially update alert preferences', operationId: 'patchAlertPreferences', security: auth,
        requestBody: body(ref('PreferencesPatchRequest')),
        responses: { 200: response('Preferences updated', ref('PreferencesResponse')), ...errorResponses },
      },
    },
    '/crops': {
      post: {
        tags: ['Crops'], summary: 'Crear cultivo', operationId: 'createCrop', security: auth,
        requestBody: body(ref('CropCreateRequest')),
        responses: {
          201: response('Cultivo creado', ref('CropCreatedResponse')),
          ...errorResponses,
          409: response('Ya existe un cultivo con ese nombre para el propietario'),
        },
      },
      get: {
        tags: ['Crops'], summary: 'Listar cultivos accesibles', operationId: 'listCrops', security: auth,
        parameters: [
          { name: 'page', in: 'query', schema: { type: 'integer', minimum: 1, default: 1 } },
          { name: 'limit', in: 'query', schema: { type: 'integer', minimum: 1, maximum: 100, default: 20 } },
          { name: 'health', in: 'query', schema: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] } },
          { name: 'q', in: 'query', schema: { type: 'string', maxLength: 100 }, description: 'Busca por nombre' },
          { name: 'sort', in: 'query', schema: { type: 'string', example: 'lastUpdated:DESC' } },
        ],
        responses: { 200: response('Cultivos y paginacion', ref('CropListResponse')), ...errorResponses },
      },
    },
    '/crops/{cropId}': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      get: {
        tags: ['Crops'], summary: 'Obtener detalle de cultivo', operationId: 'getCrop', security: auth,
        responses: {
          200: response('Detalle del cultivo', ref('CropDetailResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
      patch: {
        tags: ['Crops'], summary: 'Actualizar nombre o descripcion', operationId: 'updateCrop', security: auth,
        requestBody: body(ref('CropUpdateRequest')),
        responses: {
          200: response('Cultivo actualizado', ref('CropDetailResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          409: response('Ya existe un cultivo con ese nombre para el propietario'),
        },
      },
      delete: {
        tags: ['Crops'], summary: 'Eliminar cultivo', operationId: 'deleteCrop', security: auth,
        parameters: [{ name: 'deletePlants', in: 'query', required: false, schema: { type: 'boolean', default: false }, description: 'Si es true elimina las plantas asociadas; por defecto se conservan y se desvinculan del cultivo.' }],
        responses: {
          204: response('Cultivo eliminado'),
          401: errorResponses[401],
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
    },
    '/crops/{cropId}/location': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      put: {
        tags: ['Crops'], summary: 'Cambiar ubicacion del cultivo', operationId: 'updateCropLocation', security: auth,
        description: 'Actualiza tambien la ubicacion de las plantas asociadas que todavia heredan la ubicacion del cultivo.',
        requestBody: body(ref('CropLocationRequest')),
        responses: {
          200: response('Ubicacion actualizada', ref('CropLocationResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
    },
    '/crops/{cropId}/photos': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      post: {
        tags: ['Crops'],
        summary: 'Upload crop photos',
        operationId: 'uploadCropPhotos',
        security: auth,
        requestBody: {
          required: true,
          content: {
            'multipart/form-data': {
              schema: {
                type: 'object',
                required: ['photos'],
                properties: {
                  photos: {
                    type: 'array',
                    minItems: 1,
                    maxItems: 5,
                    items: { type: 'string', format: 'binary' },
                  },
                },
              },
            },
          },
        },
        responses: {
          201: response('Photos uploaded', ref('PhotosResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          413: response('A photo exceeds 5 MiB'),
          422: response('The crop already has 20 photos'),
          502: response('Photo storage failed'),
          503: response('Photo storage is not configured'),
        },
      },
    },
    '/crops/{cropId}/photos/{photoId}': {
      parameters: [
        { $ref: '#/components/parameters/CropId' },
        { name: 'photoId', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } },
      ],
      delete: {
        tags: ['Crops'],
        summary: 'Delete a crop photo',
        operationId: 'deleteCropPhoto',
        security: auth,
        responses: {
          204: response('Photo deleted'),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
    },
    '/crops/{cropId}/plants': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      post: {
        tags: ['Crops'], summary: 'Crear y asociar plantas en lote', operationId: 'addPlantsToCrop', security: auth,
        description: 'Only the crop owner can add plants. If both coordinates are omitted, each plant inherits the crop location; otherwise both coordinates are required. Each speciesId must exist in the catalog, and its verified non-null limits are copied to environmentRequirements.',
        requestBody: body(ref('CropAddPlantsRequest')),
        responses: {
          201: response('Plantas creadas y asociadas', ref('CropPlantsCreatedResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
      get: {
        tags: ['Crops'], summary: 'Listar plantas del cultivo', operationId: 'listCropPlants', security: auth,
        parameters: [
          { name: 'page', in: 'query', schema: { type: 'integer', minimum: 1, default: 1 } },
          { name: 'limit', in: 'query', schema: { type: 'integer', minimum: 1, maximum: 100, default: 20 } },
          { name: 'health', in: 'query', schema: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] } },
          { name: 'type', in: 'query', schema: { type: 'string', maxLength: 50 } },
        ],
        responses: {
          200: response('Plantas y paginacion', ref('CropPlantListResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
        },
      },
    },
    '/crops/{cropId}/forecast': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      get: {
        tags: ['Crops'], summary: 'Obtener pronostico del cultivo', operationId: 'getCropForecast', security: auth,
        parameters: forecastParameters,
        responses: {
          200: response('Pronostico para la ubicacion del cultivo', ref('ForecastResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          503: response('Pronostico no disponible'),
        },
      },
    },
    '/crops/{cropId}/alerts': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      get: {
        tags: ['Crops'], summary: 'Consultar alertas climáticas de las plantas del cultivo', operationId: 'getCropClimateAlerts', security: auth,
        parameters: forecastParameters,
        description: 'Calcula alertas actuales comparando el pronóstico con los límites ambientales configurados en cada planta. Solo considera plantas con límites definidos.',
        responses: {
          200: response('Alertas climáticas calculadas', ref('ClimateAlertsResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          503: response('Pronóstico no disponible'),
        },
      },
    },
    '/crops/{cropId}/users': {
      parameters: [{ $ref: '#/components/parameters/CropId' }],
      post: {
        tags: ['Crops'], summary: 'Compartir cultivo con un usuario', operationId: 'shareCrop', security: auth,
        description: 'Solo el propietario puede compartir el cultivo. El propietario no puede agregarse como miembro y no se permiten miembros duplicados.',
        requestBody: body(ref('CropShareRequest')),
        responses: {
          201: response('Cultivo compartido'),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          409: response('El usuario ya es miembro del cultivo'),
          422: response('No se puede compartir el cultivo con su propietario'),
        },
      },
    },
    '/crops/{cropId}/users/{userId}': {
      parameters: [
        { $ref: '#/components/parameters/CropId' },
        { name: 'userId', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } },
      ],
      delete: {
        tags: ['Crops'], summary: 'Quitar miembro o dejar el cultivo', operationId: 'unshareCrop', security: auth,
        description: 'El propietario puede quitar miembros; un miembro puede quitarse a si mismo. El propietario no se puede quitar.',
        responses: {
          204: response('Miembro eliminado del cultivo'),
          401: errorResponses[401],
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          422: response('El propietario no se puede eliminar del cultivo'),
        },
      },
    },
    '/plants': {
      post: {
        tags: ['Plants'], summary: 'Crear planta', operationId: 'createPlant', security: auth,
        description: 'A speciesId must exist in the catalog. Linking a species copies its verified non-null limits to environmentRequirements.',
        requestBody: body(ref('PlantCreateRequest')),
        responses: { 201: response('Planta creada', ref('PlantCreatedResponse')), ...errorResponses },
      },
      get: {
        tags: ['Plants'], summary: 'Listar plantas accesibles', operationId: 'listPlants', security: auth,
        parameters: [
          { name: 'page', in: 'query', schema: { type: 'integer', minimum: 1, default: 1 } },
          { name: 'limit', in: 'query', schema: { type: 'integer', minimum: 1, maximum: 100, default: 20 } },
          { name: 'cropId', in: 'query', schema: { type: 'string', format: 'uuid' } },
          { name: 'type', in: 'query', schema: { type: 'string', maxLength: 50 } },
          { name: 'health', in: 'query', schema: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] } },
          { name: 'q', in: 'query', schema: { type: 'string', maxLength: 100 } },
          { name: 'sort', in: 'query', schema: { type: 'string', example: 'lastUpdated:DESC' } },
        ],
        responses: { 200: response('Plantas y paginacion', ref('PlantListResponse')), ...errorResponses },
      },
    },
    '/plants/{plantId}': {
      parameters: [{ $ref: '#/components/parameters/PlantId' }],
      get: {
        tags: ['Plants'], summary: 'Obtener detalle de planta', operationId: 'getPlant', security: auth,
        description: 'El creador o un miembro del cultivo asociado puede consultar la planta. Las modificaciones quedan reservadas al creador o propietario del cultivo.',
        responses: { 200: response('Detalle de planta', ref('PlantDetailResponse')), ...errorResponses, 404: { $ref: '#/components/responses/NotFound' } },
      },
      patch: {
        tags: ['Plants'], summary: 'Actualizar planta', operationId: 'updatePlant', security: auth,
        description: 'Only the creator or crop owner can update the plant. cropId can be changed or set to null to unlink it. Manually changing the location or changing the crop disables inherited location. A speciesId must exist in the catalog; linking it copies its verified non-null limits. Unlinking a species clears only limits that came from that species.',
        requestBody: body(ref('PlantUpdateRequest')),
        responses: { 200: response('Planta actualizada', ref('PlantDetailResponse')), ...errorResponses, 404: { $ref: '#/components/responses/NotFound' } },
      },
      delete: {
        tags: ['Plants'], summary: 'Eliminar planta', operationId: 'deletePlant', security: auth,
        description: 'Solo el creador o propietario del cultivo puede eliminarla. Sus fotos asociadas tambien se eliminan.',
        responses: { 204: response('Planta y sus fotografias eliminadas'), 401: errorResponses[401], 404: { $ref: '#/components/responses/NotFound' } },
      },
    },
    '/plants/{plantId}/alerts': {
      parameters: [{ $ref: '#/components/parameters/PlantId' }],
      get: {
        tags: ['Plants'], summary: 'Consultar alertas climáticas de una planta', operationId: 'getPlantClimateAlerts', security: auth,
        parameters: forecastParameters,
        description: 'Evalúa temperatura mínima/máxima, humedad media y precipitación diaria frente a los límites ambientales opcionales configurados en la planta.',
        responses: {
          200: response('Alertas climáticas calculadas', ref('ClimateAlertsResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: { $ref: '#/components/responses/NotFound' },
          503: response('Pronóstico no disponible'),
        },
      },
    },
    '/plants/{plantId}/care': {
      parameters: [{ $ref: '#/components/parameters/PlantId' }],
      get: {
        tags: ['Plants'], summary: 'Get care information for a plant species', operationId: 'getPlantCare', security: auth,
        description: 'Requires read access to the plant. Unverified agronomic fields are returned as null.',
        responses: {
          200: response('Plant care information', ref('PlantCareResponse')),
          ...errorResponses,
          403: { $ref: '#/components/responses/Forbidden' },
          404: response('Plant not found or care data unavailable'),
          422: response('The plant has no linked species'),
        },
      },
    },
    '/plants/{plantId}/photos': {
      parameters: [{ $ref: '#/components/parameters/PlantId' }],
      post: {
        tags: ['Plants'], summary: 'Subir fotografias', operationId: 'uploadPlantPhotos', security: auth,
        description: 'Solo el creador o propietario del cultivo puede cargar fotos. Admite JPEG/PNG, hasta 5 archivos por solicitud y 20 fotos por planta.',
        requestBody: {
          required: true,
          content: { 'multipart/form-data': { schema: { type: 'object', required: ['photos'], properties: { photos: { type: 'array', maxItems: 5, items: { type: 'string', format: 'binary' } } } } } },
        },
        responses: {
          201: response('Fotografias cargadas', ref('PhotosResponse')),
          ...errorResponses,
          404: { $ref: '#/components/responses/NotFound' },
          503: response('Almacenamiento de fotos no configurado'),
        },
      },
    },
    '/plants/{plantId}/photos/{photoId}': {
      parameters: [
        { $ref: '#/components/parameters/PlantId' },
        { name: 'photoId', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } },
      ],
      delete: {
        tags: ['Plants'], summary: 'Eliminar fotografia', operationId: 'deletePlantPhoto', security: auth,
        responses: { 204: response('Fotografia eliminada'), 401: errorResponses[401], 404: { $ref: '#/components/responses/NotFound' } },
      },
    },
  },
  components: {
    securitySchemes: { bearerAuth: { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' } },
    parameters: {
      PlantId: { name: 'plantId', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } },
      CropId: { name: 'cropId', in: 'path', required: true, schema: { type: 'string', format: 'uuid' } },
    },
    responses: {
      ValidationError: { description: 'Datos de entrada invalidos', content: json(ref('ErrorResponse')) },
      Unauthorized: { description: 'Token ausente, invalido o credenciales incorrectas', content: json(ref('ErrorResponse')) },
      Forbidden: { description: 'El usuario autenticado no tiene permiso para esta operacion', content: json(ref('ErrorResponse')) },
      NotFound: { description: 'Recurso no encontrado', content: json(ref('ErrorResponse')) },
    },
    schemas: {
      ErrorResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', properties: { code: { type: 'string' }, details: { type: 'array', items: { type: 'object', additionalProperties: true } } } } } },
      Identity: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, usernameEmail: { type: 'string', format: 'email' } } },
      IdentityResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, user: ref('Identity') } },
      LoginRequest: { type: 'object', required: ['usernameEmail', 'password'], properties: { usernameEmail: { type: 'string', format: 'email', maxLength: 255 }, password: { type: 'string', format: 'password', minLength: 1 } } },
      LoginResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, user: ref('Identity'), token: { type: 'string' } } },
      RegistrationRequest: { type: 'object', required: ['firstName', 'lastName', 'usernameEmail', 'password', 'locationLatitude', 'locationLongitude'], properties: { firstName: { type: 'string', maxLength: 50 }, lastName: { type: 'string', maxLength: 50 }, usernameEmail: { type: 'string', format: 'email', maxLength: 255 }, password: { type: 'string', format: 'password' }, alerts: { type: 'boolean', default: true }, locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 }, city: { type: 'string', maxLength: 100 }, country: { type: 'string', maxLength: 100 } } },
      Profile: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, firstName: { type: 'string' }, lastName: { type: 'string' }, usernameEmail: { type: 'string', format: 'email' }, alerts: { type: 'boolean' }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, city: { type: 'string', nullable: true }, country: { type: 'string', nullable: true }, createdAt: { type: 'string', format: 'date-time' } } },
      ProfileResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, user: ref('Profile') } },
      ProfileUpdateRequest: { type: 'object', minProperties: 1, properties: { firstName: { type: 'string', maxLength: 50 }, lastName: { type: 'string', maxLength: 50 }, city: { type: 'string', maxLength: 100, nullable: true }, country: { type: 'string', maxLength: 100, nullable: true } } },
      PasswordChangeRequest: { type: 'object', required: ['currentPassword', 'newPassword'], properties: { currentPassword: { type: 'string', format: 'password' }, newPassword: { type: 'string', format: 'password' } } },
      LocationRequest: { type: 'object', required: ['locationLatitude', 'locationLongitude'], properties: { locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 }, city: { type: 'string', maxLength: 100, nullable: true }, country: { type: 'string', maxLength: 100, nullable: true } } },
      LocationResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, user: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, usernameEmail: { type: 'string', format: 'email' }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, city: { type: 'string', nullable: true }, country: { type: 'string', nullable: true } } } } },
      Preferences: { type: 'object', properties: { alerts: { type: 'boolean' }, notifyOnImprovement: { type: 'boolean' }, notifyOnWorsening: { type: 'boolean' }, minUrgency: { type: 'string', enum: ['low', 'medium', 'high', 'so_high'] } } },
      PreferencesRequest: { type: 'object', required: ['alerts'], properties: { alerts: { type: 'boolean' }, notifyOnImprovement: { type: 'boolean', default: false }, notifyOnWorsening: { type: 'boolean', default: true }, minUrgency: { type: 'string', enum: ['low', 'medium', 'high', 'so_high'], default: 'medium' } } },
      PreferencesPatchRequest: { type: 'object', minProperties: 1, additionalProperties: false, properties: { alerts: { type: 'boolean' }, notifyOnImprovement: { type: 'boolean' }, notifyOnWorsening: { type: 'boolean' }, minUrgency: { type: 'string', enum: ['low', 'medium', 'high', 'so_high'] } } },
      PreferencesResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, preferences: ref('Preferences') } },
      ForecastResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, forecast: { type: 'object', properties: { location: { type: 'object', properties: { latitude: { type: 'number' }, longitude: { type: 'number' } } }, source: { type: 'string' }, fetchedAt: { type: 'string', format: 'date-time' }, days: { type: 'integer', minimum: 1, maximum: 16 }, daily: { type: 'array', items: { type: 'object', properties: { date: { type: 'string', format: 'date' }, tempMin: { type: 'number', nullable: true }, tempMax: { type: 'number', nullable: true }, precipitationMm: { type: 'number', nullable: true }, precipitationProbability: { type: 'integer', nullable: true }, humidity: { type: 'integer', nullable: true } } } } } } } },
      EnvironmentRequirements: { type: 'object', minProperties: 1, properties: { temperatureMinC: { type: 'number', minimum: -100, maximum: 70 }, temperatureMaxC: { type: 'number', minimum: -100, maximum: 70 }, humidityMinPercent: { type: 'number', minimum: 0, maximum: 100 }, humidityMaxPercent: { type: 'number', minimum: 0, maximum: 100 }, precipitationMinMm: { type: 'number', minimum: 0, maximum: 1000, description: 'Lluvia mínima diaria, no equivale por sí sola a una recomendación de riego.' }, precipitationMaxMm: { type: 'number', minimum: 0, maximum: 1000 } }, description: 'Environmental limits. When a species is linked, verified non-null species limits are authoritative; unlinked plants may retain existing explicitly configured limits.' },
      ClimateAlert: { type: 'object', properties: { id: { type: 'string' }, plantId: { type: 'string', format: 'uuid' }, plantName: { type: 'string' }, date: { type: 'string', format: 'date' }, metric: { type: 'string', enum: ['tempMin', 'tempMax', 'humidity', 'precipitationMm'] }, condition: { type: 'string', enum: ['below_minimum', 'above_maximum'] }, observed: { type: 'number' }, limit: { type: 'number' }, unit: { type: 'string' }, severity: { type: 'string', enum: ['warning'] }, message: { type: 'string' } } },
      ClimateAlertsResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, source: { type: 'string', nullable: true }, generatedAt: { type: 'string', format: 'date-time' }, days: { type: 'integer', minimum: 1, maximum: 16 }, alertCount: { type: 'integer' }, alerts: { type: 'array', items: ref('ClimateAlert') } } },
      PlantCreateRequest: { type: 'object', required: ['name', 'type', 'locationLatitude', 'locationLongitude'], properties: { name: { type: 'string', maxLength: 100 }, description: { type: 'string', maxLength: 500, nullable: true }, type: { type: 'string', maxLength: 50 }, age: { type: 'integer', minimum: 0 }, locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 }, cropId: { type: 'string', format: 'uuid', nullable: true, description: 'Cultivo opcional. Se requiere ser su propietario.' }, speciesId: { type: 'string', maxLength: 100, description: 'Existing catalog species; linking copies its verified limits.' }, environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true } } },
      PlantUpdateRequest: { type: 'object', minProperties: 1, properties: { name: { type: 'string', maxLength: 100 }, description: { type: 'string', maxLength: 500, nullable: true }, type: { type: 'string', maxLength: 50 }, age: { type: 'integer', minimum: 0 }, locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 }, cropId: { type: 'string', format: 'uuid', nullable: true }, speciesId: { type: 'string', maxLength: 100, nullable: true, description: 'Existing catalog species, or null to unlink.' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true, description: 'For a linked plant, species-derived limits remain authoritative.' } } },
      SpeciesSearchResult: { type: 'object', properties: { id: { type: 'string' }, commonName: { type: 'string' }, scientificName: { type: 'string' }, category: { type: 'string', nullable: true } } },
      SpeciesSearchResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, species: { type: 'array', items: ref('SpeciesSearchResult') }, pagination: { type: 'object', properties: { page: { type: 'integer' }, limit: { type: 'integer' }, total: { type: 'integer' } } } } },
      LinkedSpecies: { type: 'object', nullable: true, properties: { id: { type: 'string' }, commonName: { type: 'string' }, scientificName: { type: 'string' } } },
      PlantCare: { type: 'object', required: ['source'], properties: { temperatureMinC: { type: 'number', nullable: true }, temperatureMaxC: { type: 'number', nullable: true }, humidityMinPercent: { type: 'number', nullable: true }, humidityMaxPercent: { type: 'number', nullable: true }, wateringIntervalDays: { type: 'integer', nullable: true }, sunlight: { type: 'string', nullable: true }, notes: { type: 'string', nullable: true }, source: { type: 'string' }, sourceRef: { type: 'string', nullable: true } } },
      PlantCareResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, care: ref('PlantCare') } },
      Photo: { type: 'object', required: ['id', 'url', 'createdAt'], properties: { id: { type: 'string', format: 'uuid' }, url: { type: 'string', format: 'uri' }, createdAt: { type: 'string', format: 'date-time' } } },
      Plant: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, type: { type: 'string' }, description: { type: 'string', nullable: true }, age: { type: 'integer', nullable: true }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, cropId: { type: 'string', format: 'uuid', nullable: true }, speciesId: { type: 'string', nullable: true }, species: ref('LinkedSpecies'), environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true }, photos: { type: 'array', items: ref('Photo') }, createdAt: { type: 'string', format: 'date-time' }, lastUpdated: { type: 'string', format: 'date-time' } } },
      PlantSummary: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, type: { type: 'string' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, cropId: { type: 'string', format: 'uuid', nullable: true }, species: ref('LinkedSpecies'), environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true }, lastUpdated: { type: 'string', format: 'date-time' } } },
      CropPlant: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, description: { type: 'string', nullable: true }, type: { type: 'string' }, age: { type: 'integer', nullable: true }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, cropId: { type: 'string', format: 'uuid' }, speciesId: { type: 'string', nullable: true }, species: ref('LinkedSpecies'), thumbnailUrl: { type: 'string', format: 'uri', nullable: true }, environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true }, createdAt: { type: 'string', format: 'date-time' }, lastUpdated: { type: 'string', format: 'date-time' } } },
      PlantCreatedResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, plant: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true }, health: { type: 'string' }, createdAt: { type: 'string', format: 'date-time' } } } } },
      PlantDetailResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, plant: ref('Plant') } },
      PlantListResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, plants: { type: 'array', items: ref('PlantSummary') }, pagination: { type: 'object', properties: { page: { type: 'integer' }, limit: { type: 'integer' }, total: { type: 'integer' } } } } },
      PhotosResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, photos: { type: 'array', items: ref('Photo') } } },
      CropCreateRequest: { type: 'object', required: ['name', 'locationLatitude', 'locationLongitude'], properties: { name: { type: 'string', maxLength: 100 }, description: { type: 'string', maxLength: 500 }, locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 } } },
      CropUpdateRequest: { type: 'object', minProperties: 1, properties: { name: { type: 'string', maxLength: 100 }, description: { type: 'string', maxLength: 500, nullable: true } } },
      CropLocationRequest: { type: 'object', required: ['locationLatitude', 'locationLongitude'], properties: { locationLatitude: { type: 'number', minimum: -90, maximum: 90 }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 } } },
      CropShareRequest: { type: 'object', required: ['usernameEmail'], properties: { usernameEmail: { type: 'string', format: 'email', maxLength: 255 } } },
      CropAddPlantsRequest: { type: 'object', required: ['plants'], properties: { plants: { type: 'array', minItems: 1, maxItems: 50, items: { type: 'object', required: ['name', 'type'], properties: { name: { type: 'string', maxLength: 100 }, description: { type: 'string', maxLength: 500 }, type: { type: 'string', maxLength: 50 }, age: { type: 'integer', minimum: 0, maximum: 2147483647 }, speciesId: { type: 'string', maxLength: 100, description: 'Existing catalog species; linking copies its verified limits.' }, environmentRequirements: { allOf: [ref('EnvironmentRequirements')], nullable: true }, locationLatitude: { type: 'number', minimum: -90, maximum: 90, description: 'Opcional. Enviar junto con locationLongitude; si se omite, la planta hereda la ubicacion del cultivo.' }, locationLongitude: { type: 'number', minimum: -180, maximum: 180 } } } } } },
      CropCreated: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] } } },
      CropSummary: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, plantCount: { type: 'integer' }, role: { type: 'string', enum: ['owner', 'member'] }, createdAt: { type: 'string', format: 'date-time' }, lastUpdated: { type: 'string', format: 'date-time' }, thumbnailUrl: { type: 'string', format: 'uri', nullable: true } } },
      Crop: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, description: { type: 'string', nullable: true }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, plants: { type: 'array', items: { type: 'string', format: 'uuid' } }, photos: { type: 'array', items: ref('Photo') }, users: { type: 'array', items: { type: 'string', format: 'uuid' }, description: 'Incluye al propietario y a los miembros del cultivo.' }, activeAlerts: { type: 'integer' }, createdAt: { type: 'string', format: 'date-time' }, lastUpdated: { type: 'string', format: 'date-time' } } },
      CropCreatedResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, crop: ref('CropCreated') } },
      CropDetailResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, crop: ref('Crop') } },
      CropLocationResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, crop: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, locationLatitude: { type: 'number' }, locationLongitude: { type: 'number' } } } } },
      CropPlantsCreatedResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, crop: { type: 'object', properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, plants: { type: 'array', items: { type: 'string', format: 'uuid' }, description: 'All plant IDs belonging to the crop.' } } }, plants: { type: 'array', items: { type: 'object', required: ['id', 'name', 'type', 'health', 'cropId'], properties: { id: { type: 'string', format: 'uuid' }, name: { type: 'string' }, type: { type: 'string' }, health: { type: 'string', enum: ['Healthy', 'Monitoring', 'Warning', 'Emergency'] }, cropId: { type: 'string', format: 'uuid' } } } } } },
      CropListResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, crops: { type: 'array', items: ref('CropSummary') }, pagination: { type: 'object', properties: { page: { type: 'integer' }, limit: { type: 'integer' }, total: { type: 'integer' } } } } },
      CropPlantListResponse: { type: 'object', properties: { message: { type: 'string' }, error: { type: 'object', nullable: true }, plants: { type: 'array', items: ref('CropPlant') }, pagination: { type: 'object', properties: { page: { type: 'integer' }, limit: { type: 'integer' }, total: { type: 'integer' } } } } },
    },
  },
};