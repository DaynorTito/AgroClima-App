export const createCropAccessGateway = ({ cropRepository }) => ({
  async findMembership({ cropId, userId }) {
    const crop = await cropRepository.findById(cropId);
    if (!crop) {
      return null;
    }
    if (crop.ownerId === userId) {
      return { role: 'owner' };
    }
    const isMember = await cropRepository.isMember(cropId, userId);
    return { role: isMember ? 'member' : null };
  },

  async listAccessibleCropIds(userId) {
    return cropRepository.listAccessibleIds(userId);
  },
});
