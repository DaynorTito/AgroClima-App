import {
  validateRegistration,
  validateProfileUpdate,
  validatePasswordChange,
  validateLocation,
  validatePreferences,
  validatePreferencesPatch,
  validateForecastQuery,
} from '../validators/userValidator.js';
import {
  toIdentity,
  toProfile,
  toLocation,
  toPreferences,
} from '../presenters/userPresenter.js';

export const createUserController = ({ userService, forecastService }) => ({
  register: async (req, res) => {
    const user = await userService.register(validateRegistration(req.body));
    res.status(201).json({
      message: 'User created successfully',
      error: null,
      user: toIdentity(user),
    });
  },

  getProfile: async (req, res) => {
    res.json({
      message: 'User retrieved successfully',
      error: null,
      user: toProfile(req.user),
    });
  },

  updateProfile: async (req, res) => {
    const user = await userService.updateProfile(req.user.id, validateProfileUpdate(req.body));
    res.json({
      message: 'User updated successfully',
      error: null,
      user: toProfile(user),
    });
  },

  changePassword: async (req, res) => {
    const user = await userService.changePassword(req.user.id, validatePasswordChange(req.body));
    res.json({
      message: 'Password updated successfully',
      error: null,
      user: toIdentity(user),
    });
  },

  changeLocation: async (req, res) => {
    const user = await userService.changeLocation(req.user.id, validateLocation(req.body));
    res.json({
      message: 'Location updated successfully',
      error: null,
      user: toLocation(user),
    });
  },

  getForecast: async (req, res) => {
    const { days } = validateForecastQuery(req.query);
    const forecast = await forecastService.getForecast({
      latitude: req.user.locationLatitude,
      longitude: req.user.locationLongitude,
      days,
    });
    res.json({
      message: 'Forecast retrieved successfully',
      error: null,
      forecast,
    });
  },

  getPreferences: async (req, res) => {
    res.json({
      message: 'Preferences retrieved successfully',
      error: null,
      preferences: toPreferences(req.user),
    });
  },

  updatePreferences: async (req, res) => {
    const user = await userService.updatePreferences(req.user.id, validatePreferences(req.body));
    res.json({
      message: 'Preferences updated successfully',
      error: null,
      preferences: toPreferences(user),
    });
  },

  patchPreferences: async (req, res) => {
    const user = await userService.updatePreferences(
      req.user.id,
      validatePreferencesPatch(req.body),
    );
    res.json({
      message: 'Preferences updated successfully',
      error: null,
      preferences: toPreferences(user),
    });
  },

  deleteAccount: async (req, res) => {
    await userService.deleteAccount(req.user.id);
    res.status(204).send();
  },
});
