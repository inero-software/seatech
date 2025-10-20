import { KeycloakProfile, KeycloakTokenParsed } from 'keycloak-js';

export function getUserAttributeFromToken<T>(
  token: KeycloakTokenParsed,
  attributeName: string,
): string | null {
  const user = mapTokenToKeycloakUser(token);
  return getUserAttribute(user, attributeName);
}

export function getUserAttribute<T>(
  user: KeycloakProfile | null,
  attributeName: string,
): string | null {
  if (!user) return null;

  return (user.attributes?.[attributeName] as string) ?? null;
}

export function getKeycloakUserAttribute<T>(
  user: KeycloakTokenParsed,
  attributeName: string,
): T | null {
  if (!user) return null;
  return user['attributes']?.[attributeName] ?? null;
}

export function mapTokenToKeycloakUser(
  token: KeycloakTokenParsed | undefined,
): KeycloakProfile | null {
  if (!token) return null;

  const user: KeycloakProfile = {
    id: token['sub'],
    email: token['email'],
    username: token['preferred_username'],
    firstName: token['given_name'],
    lastName: token['family_name'],
    attributes: {},
  };

  mapTokenAttributes(user, token);
  return user;
}

export function mapTokenAttributes(
  user: KeycloakProfile,
  token: KeycloakTokenParsed,
): void {
  const attributes = token['attributes'];
  if (!!attributes) {
    Object.keys(attributes).forEach((key) => {
      if (!user || !user.attributes) {
        user.attributes = {};
      }
      user.attributes[key] = attributes[key];
    });
  }
}

export function fillUserAttribute(
  user: KeycloakProfile,
  key: string,
  value: string,
): void {
  if (!user.attributes) {
    user.attributes = {};
  }
  if (!user.attributes[key]) {
    user.attributes[key] = [];
  }
  (user?.attributes[key] as string[])[0] = value;
}

export function getUserLocaleFromToken(
  token: KeycloakTokenParsed | undefined,
): string | null {
  if (!token) return null;

  if (!!token['locale']) {
    return token['locale'];
  }

  return getUserAttributeFromToken(token, 'locale');
}

export function setUserLocale(user: KeycloakProfile, locale: string): void {
  fillUserAttribute(user, 'locale', locale);
}
