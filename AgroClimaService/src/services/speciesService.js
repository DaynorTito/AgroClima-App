const normalizeSearchText = (value) =>
  String(value ?? '')
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .toLowerCase();

export const createSpeciesService = ({ speciesRepository }) => ({
  async search({ q, page, limit }) {
    const needle = normalizeSearchText(q);
    const allSpecies = await speciesRepository.search();
    const matches = allSpecies.filter((species) => {
      const searchable = [
        species.commonName,
        species.scientificName,
        ...(Array.isArray(species.aliases) ? species.aliases : []),
      ]
        .map(normalizeSearchText)
        .join(' ');
      return searchable.includes(needle);
    });

    const offset = (page - 1) * limit;
    return {
      species: matches.slice(offset, offset + limit),
      total: matches.length,
    };
  },

  async findById(id) {
    return speciesRepository.findById(id);
  },
});
