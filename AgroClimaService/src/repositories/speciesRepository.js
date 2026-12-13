const toPlain = (instance) => (instance ? instance.get({ plain: true }) : null);

const normalize = (value) =>
  value
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLocaleLowerCase();

export const createSpeciesRepository = ({ Species }) => ({
  async findById(id) {
    return toPlain(await Species.findByPk(id));
  },

  async findByIds(ids) {
    if (ids.length === 0) {
      return [];
    }
    const species = await Species.findAll({ where: { id: ids } });
    return species.map(toPlain);
  },

  async search({ q, page, limit }) {
    const rows = await Species.findAll({
      attributes: ['id', 'commonName', 'scientificName', 'category', 'aliases'],
      order: [
        ['commonName', 'ASC'],
        ['id', 'ASC'],
      ],
    });
    const query = normalize(q);
    const matches = rows
      .map(toPlain)
      .filter((species) =>
        [species.commonName, species.scientificName, ...(species.aliases ?? [])].some((value) =>
          normalize(value).includes(query),
        ),
      );
    const offset = (page - 1) * limit;
    return {
      species: matches.slice(offset, offset + limit),
      total: matches.length,
    };
  },
});
