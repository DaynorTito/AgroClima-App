export const initialSpeciesCatalog = [
  {
    id: 'solanum-tuberosum',
    commonName: 'potato',
    scientificName: 'Solanum tuberosum',
    aliases: ['papa', 'patata'],
  },
  {
    id: 'chenopodium-quinoa',
    commonName: 'quinoa',
    scientificName: 'Chenopodium quinoa',
    aliases: ['quinua'],
  },
  {
    id: 'zea-mays',
    commonName: 'maize',
    scientificName: 'Zea mays',
    aliases: ['maiz'],
  },
  {
    id: 'hordeum-vulgare',
    commonName: 'barley',
    scientificName: 'Hordeum vulgare',
    aliases: ['cebada'],
  },
  {
    id: 'vicia-faba',
    commonName: 'faba bean',
    scientificName: 'Vicia faba',
    aliases: ['haba'],
  },
  {
    id: 'oxalis-tuberosa',
    commonName: 'oca',
    scientificName: 'Oxalis tuberosa',
    aliases: ['oca'],
  },
  {
    id: 'triticum-aestivum',
    commonName: 'wheat',
    scientificName: 'Triticum aestivum',
    aliases: ['trigo'],
  },
  {
    id: 'allium-cepa',
    commonName: 'onion',
    scientificName: 'Allium cepa',
    aliases: ['cebolla'],
  },
  {
    id: 'solanum-lycopersicum',
    commonName: 'tomato',
    scientificName: 'Solanum lycopersicum',
    aliases: ['tomate'],
  },
  {
    id: 'daucus-carota',
    commonName: 'carrot',
    scientificName: 'Daucus carota',
    aliases: ['zanahoria'],
  },
].map((species) => ({
  ...species,
  category: null,
  temperatureMinC: null,
  temperatureMaxC: null,
  humidityMinPercent: null,
  humidityMaxPercent: null,
  precipitationMinMm: null,
  precipitationMaxMm: null,
  wateringIntervalDays: null,
  sunlight: null,
  notes: null,
  source: 'FAO ECOCROP',
  sourceRef: null,
  license: 'CC BY 4.0',
}));

export const seedSpeciesCatalog = async (queryInterface, existingTransaction) => {
  const now = new Date();
  const records = initialSpeciesCatalog.map((species) => ({
    id: species.id,
    common_name: species.commonName,
    scientific_name: species.scientificName,
    category: species.category,
    aliases: JSON.stringify(species.aliases),
    temperature_min_c: species.temperatureMinC,
    temperature_max_c: species.temperatureMaxC,
    humidity_min_percent: species.humidityMinPercent,
    humidity_max_percent: species.humidityMaxPercent,
    precipitation_min_mm: species.precipitationMinMm,
    precipitation_max_mm: species.precipitationMaxMm,
    watering_interval_days: species.wateringIntervalDays,
    sunlight: species.sunlight,
    notes: species.notes,
    source: species.source,
    source_ref: species.sourceRef,
    license: species.license,
    created_at: now,
    updated_at: now,
  }));

  const upsert = (transaction) =>
    queryInterface.bulkInsert('species', records, {
      transaction,
      updateOnDuplicate: [
        'common_name',
        'scientific_name',
        'category',
        'aliases',
        'temperature_min_c',
        'temperature_max_c',
        'humidity_min_percent',
        'humidity_max_percent',
        'precipitation_min_mm',
        'precipitation_max_mm',
        'watering_interval_days',
        'sunlight',
        'notes',
        'source',
        'source_ref',
        'license',
      ],
    });

  if (existingTransaction) {
    await upsert(existingTransaction);
    return;
  }

  const transaction = await queryInterface.sequelize.transaction();
  try {
    await upsert(transaction);
    await transaction.commit();
  } catch (error) {
    await transaction.rollback();
    throw error;
  }
};
