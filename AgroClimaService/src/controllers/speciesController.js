import { validateSpeciesSearchQuery } from '../validators/speciesValidator.js';
import { toSpeciesSummary } from '../presenters/speciesPresenter.js';

export const createSpeciesController = ({ speciesService }) => ({
  search: async (req, res) => {
    const query = validateSpeciesSearchQuery(req.query);
    const result = await speciesService.search(query);
    res.json({
      message: 'Species retrieved successfully',
      error: null,
      species: result.species.map(toSpeciesSummary),
      pagination: {
        page: query.page,
        limit: query.limit,
        total: result.total,
      },
    });
  },
});
