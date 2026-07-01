export type Environment = {
  production: boolean,
  keycloakUrl: string,
  keycloakRealm: string,
  imoAutocompleteTimeout: number,
  languages: string[],
  clarityProjectId: string,
  portName: string,
  manualLocale: string,

  showNoSelectedQuayWarning: boolean,
  showFormCalendarStepForAgentsWhenCreating: boolean,
  formStep4MapType: 'custom' | 'vesselfinderEmbed',
  displayCalendarInNavbar: boolean,
  enablePublicCalendar: boolean,
  enablePortCountryCode: boolean,
};
