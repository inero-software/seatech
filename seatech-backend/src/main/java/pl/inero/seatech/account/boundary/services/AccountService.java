package pl.inero.seatech.account.boundary.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.commons.auth.boundary.keycloak.dto.KeycloakUserProfileDTO;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.boundary.services.UserDataService;
import pl.inero.seatech.auth.boundary.services.UserUtils;

import static java.util.Objects.requireNonNull;
import static pl.inero.seatech.auth.entity.Attributes.LOCALE_KEY;

@Service
@RequiredArgsConstructor
public class AccountService {
    public static final String LOCALE_FALLBACK = "en";

    private final AuthContext authContext;
    private final UserDataService userDataService;

    public void updateCurrentUserData(KeycloakUserProfileDTO userData) {
        String userId = authContext.getSubject();
        KeycloakUserDTO user = userDataService.getKeycloakUser(userId);
        fillUserData(user, userData);
        userDataService.updateUser(userId, user);
    }

    private static void fillUserData(KeycloakUserDTO user, KeycloakUserProfileDTO userData) {
        UserUtils.trimUserData(userData);
        user.setFirstName(userData.getFirstName());
        user.setLastName(userData.getLastName());
        var locale = UserUtils.getAttribute(userData, LOCALE_KEY, String::trim);
        requireNonNull(user).setAttribute(LOCALE_KEY, locale);
    }

    public String getCurrentUserLocale() {
        // We can't use the locale from the JWT, because the user can change the language while having one already assigned
        KeycloakUserDTO user = userDataService.getKeycloakUser(authContext.getSubject());
        String locale = user.getFirstAttribute(LOCALE_KEY);
        return locale != null ? locale : LOCALE_FALLBACK;
    }
}
