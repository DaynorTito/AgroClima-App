import { validateSpeciesSearchQuery } from '../validators/speciesValidator.js';
import { toSpeciesSearchResult } from '../presenters/speciesPresenter.js';

export const createSpeciesController = ({ speciesService }) => ({
  search: async (req, res) => {
    const query = validateSpeciesSearchQuery(req.query);
    const { species, total } = await speciesService.search(query);
    res.json({
      message: 'Species retrieved successfully',
      error: null,
      species: species.map(toSpeciesSearchResult),
      pagination: { page: query.page, limit: query.limit, total },
    });
  },
});
