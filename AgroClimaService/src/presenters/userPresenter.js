export const toIdentity = (user) => ({
  id: user.id,
  usernameEmail: user.usernameEmail,
});

export const toProfile = (user) => ({
  id: user.id,
  firstName: user.firstName,
  lastName: user.lastName,
  usernameEmail: user.usernameEmail,
  alerts: user.alerts,
  locationLatitude: user.locationLatitude,
  locationLongitude: user.locationLongitude,
  city: user.city,
  country: user.country,
  createdAt: user.createdAt.toISOString(),
});

export const toLocation = (user) => ({
  id: user.id,
  usernameEmail: user.usernameEmail,
  locationLatitude: user.locationLatitude,
  locationLongitude: user.locationLongitude,
  city: user.city,
  country: user.country,
});

export const toPreferences = (user) => ({
  alerts: user.alerts,
  notifyOnImprovement: user.notifyOnImprovement,
  notifyOnWorsening: user.notifyOnWorsening,
  minUrgency: user.minUrgency,
});
