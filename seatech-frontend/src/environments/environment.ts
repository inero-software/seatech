export const environment = {
  // This file is just a placeholder that should be replaced with environment configuration for selected profile.
  //
  // For running the app locally use the profile below (consult package.json/angular.json for details):
  // $ npm run start-neverland-port
  //
  // For test and prod environments configuration is replaced during build time in CI/CD pipeline.

  production: false,
  keycloakUrl: '',
  keycloakRealm: '',
  imoAutocompleteTimeout: 0,
  languages: ['en'],
  portName: null,
  manualLocale: 'en',

  // feature flags
  showNoSelectedQuayWarning: true,
  showFormCalendarStepForAgentsWhenCreating: true,
  formStep4MapType: 'custom',
  displayCalendarInNavbar: true,
  enablePublicCalendar: true,
  enablePortCountryCode: false,
};
