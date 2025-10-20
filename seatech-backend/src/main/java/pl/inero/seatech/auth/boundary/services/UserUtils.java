package pl.inero.seatech.auth.boundary.services;

import pl.inero.commons.auth.boundary.keycloak.dto.KeycloakUserProfileDTO;

import java.util.List;
import java.util.function.Function;


public class UserUtils {

    public static <T> T getAttribute(KeycloakUserProfileDTO userData, String key, Function<String, T> parser) {
        var attributes = userData.getAttributes();
        List<String> values = (List<String>) attributes.get(key);
        if (values != null && !values.isEmpty()) {
            return parser.apply(values.getFirst());
        }
        return null;
    }

    public static void trimUserData(KeycloakUserProfileDTO profile) {
        if (profile != null) {
            profile.setFirstName(trimUserProfileData(profile.getFirstName()));
            profile.setLastName(trimUserProfileData(profile.getLastName()));
        }
    }

    private static String trimUserProfileData(String data) {
        return data != null && !data.isEmpty() ? data.trim() : null;
    }
}

