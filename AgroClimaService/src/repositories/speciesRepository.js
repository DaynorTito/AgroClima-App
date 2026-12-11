export const createSpeciesRepository = ({ Species }) => ({
  async search() {
    const rows = await Species.findAll({
      order: [
        ['commonName', 'ASC'],
        ['id', 'ASC'],
      ],
    });
    return rows.map((row) => row.get({ plain: true }));
  },

  async findById(id) {
    const row = await Species.findByPk(id);
    return row ? row.get({ plain: true }) : null;
  },
});
