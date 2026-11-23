import { validateLogin } from '../validators/userValidator.js';
import { toIdentity } from '../presenters/userPresenter.js';

export const createAuthController = ({ authService }) => ({
  login: async (req, res) => {
    const { user, token } = await authService.login(validateLogin(req.body));
    res.json({
      message: 'Successful access',
      error: null,
      user: toIdentity(user),
      token,
    });
  },
});
