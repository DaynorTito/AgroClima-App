export const createSpeciesService = ({ speciesRepository }) => ({
  search(query) {
    return speciesRepository.search(query);
  },
});
