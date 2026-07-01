package pl.inero.seatech.auth.boundary.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.experimental.ExtensionMethod;
import org.apache.commons.lang3.StringUtils;
import org.keycloak.representations.AccessToken;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import pl.inero.commons.auth.boundary.AuthContext;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserBaseDTO;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import pl.inero.seatech.auth.boundary.controllers.dto.UserDTO;
import pl.inero.seatech.auth.boundary.exceptions.UserException;
import pl.inero.seatech.auth.boundary.mappers.UserMapper;
import pl.inero.seatech.auth.control.repositories.UserDataRepository;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.extensions.WebClientResponseExtensions;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.boundary.exceptions.CompanyException;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.config.AppProperties;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.*;

import static pl.inero.seatech.auth.config.WebClientsConfig.KEYCLOAK_WEB_CLIENT;

@Service
@RequiredArgsConstructor
@ExtensionMethod({WebClientResponseExtensions.class})
public class UserDataService {
    @Qualifier(KEYCLOAK_WEB_CLIENT)
    private final WebClient webClient;
    private final UserDataRepository userDataRepository;
    private final AuthContext authContext;
    private final AppProperties appProperties;
    private final UserMapper userMapper;
    private final CompanyRepository companyRepository;

    private final static List<String> POTENTIAL_NOA_ISSUER_ROLES = List.of(Roles.SHIPPING_AGENT, Roles.SHIP_ADMIN, Roles.PORT_CONTROLLER, Roles.PORT_COORDINATOR);

    public UserData get(UUID userId) {
        return userDataRepository.findByUserId(userId).orElse(null);
    }

    public String getUserId() {
        return authContext.getSubject();
    }

    public UserData getOrCreate(UUID userId, Company company) {
        UserData userData = get(userId);
        if (userData == null) {
            userData = createUserData(userId, company);
        }
        return userData;
    }

    public UserData getOrCreateFromKeycloak(UUID userId) {
        UserData userData = get(userId);

        if (userData == null) {
            KeycloakUserDTO keycloakUser = getKeycloakUser(userId.toString());
            UserDTO userDTO = userMapper.mapToUserDTO(keycloakUser, null);
            userData = userMapper.mapToUserData(userId.toString(), userDTO);

            userDataRepository.save(userData);
        }

        return userData;
    }

    private UserData createUserData(UUID userId, Company company) {
        UserData userData = new UserData();
        userData.setUserId(userId);
        userData.setCompany(company);
        userData.setGivenName(authContext.getJwtClaim(AccessToken.GIVEN_NAME));
        userData.setFamilyName(authContext.getJwtClaim(AccessToken.FAMILY_NAME));
        userDataRepository.save(userData);
        return userData;
    }

    public boolean isCompanyEmpty(Company company) {
        if (userDataRepository.countUserDataByCompany(company) > 0)
            return false;

        final String uri = appProperties.getKeycloakBaseUrl() +
                "/admin/realms/" +
                appProperties.getKeycloakRealm() +
                "/users?q=company:" +
                company.getId() +
                "&max=1";

        List<KeycloakUserDTO> users = webClient.get()
                .uri(uri)
                .retrieve()
                .onStatus(HttpStatusCode::isError,
                        response -> Mono.error(
                                new UserException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not search for users.")))
                .bodyToMono(new ParameterizedTypeReference<List<KeycloakUserDTO>>() {
                })
                .block();
        return users == null || users.isEmpty();
    }

    public List<UserDTO> getUsers() {
        List<KeycloakUserDTO> users = webClient.get()
                .uri(appProperties.getKeycloakBaseUrl() + "/realms/" + appProperties.getKeycloakRealm() + "/ext/users")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<KeycloakUserDTO>>() {
                })
                .block();

        return userMapper.mapToUserDTOs(users);
    }

    private boolean isPotentialNoaIssuer(UserDTO user) {
        return user.isEnabled() && user.getRoles()
                .stream()
                .anyMatch(POTENTIAL_NOA_ISSUER_ROLES::contains);
    }

    public List<UserDTO> getPotentialIssuers() {
        return getUsers().stream()
                .filter(this::isPotentialNoaIssuer)
                .sorted(Comparator.comparing((UserDTO u) -> u.getCompanyName() == null ? StringUtils.EMPTY : u.getCompanyName())
                        .thenComparing(UserDTO::getFirstName)
                        .thenComparing(UserDTO::getLastName))
                .toList();
    }

    public List<UserDTO> getUsersWithRole(String role) {
        List<KeycloakUserDTO> users = webClient.get()
                .uri(appProperties.getKeycloakBaseUrl() + "/admin/realms/" + appProperties.getKeycloakRealm()
                        + "/clients/" + appProperties.getKeycloakClientUuid() + "/roles/" + role + "/users")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<KeycloakUserDTO>>() {
                })
                .block();

        return userMapper.mapToUserDTOs(users);
    }

    public KeycloakUserDTO getKeycloakUser(String userId) {
        return webClient.get()
                .uri(appProperties.getKeycloakBaseUrl() + "/realms/" + appProperties.getKeycloakRealm() + "/ext/users/" + userId)
                .retrieve()
                .onStatus(HttpStatusCode::isError,
                        response -> Mono
                                .error(new UserException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not get user.")))
                .bodyToMono(KeycloakUserDTO.class)
                .block();
    }

    public void enableUser(String userId, boolean enabled) {
        if (Objects.equals(userId, authContext.getSubject())) {
            throw new UserException(HttpStatus.BAD_REQUEST, "user.disable.yourself.forbidden");
        }

        webClient.put()
                .uri(appProperties.getKeycloakBaseUrl() + "/admin/realms/" + appProperties.getKeycloakRealm()
                        + "/users/" + userId)
                .bodyValue(Map.of("enabled", enabled))
                .retrieve()
                .toBodilessEntity()
                .block();
    }

    public void createUser(UserDTO user) {
        KeycloakUserDTO keycloakUser = userMapper.mapToKeycloakUserDTO(user);
        final String userId = createKeycloakUser(keycloakUser);
        if (userId != null) {
            saveUserData(userId, user);
        }
    }

    private void saveUserData(String userId, UserDTO user) {
        UserData userData = userMapper.mapToUserData(userId, user);
        sendRequiredActionsRequest(userId);
        userDataRepository.save(userData);
    }

    public String createKeycloakUser(KeycloakUserDTO user)
            throws UserException, WebClientResponseException {

        try {
            final ResponseEntity<Void> responseEntity = webClient.post()
                    .uri(appProperties.getKeycloakBaseUrl() + "/admin/realms/" + appProperties.getKeycloakRealm() + "/users")
                    .bodyValue(user)
                    .retrieve()
                    .toBodilessEntity()
                    .block();

            return responseEntity.getCreatedObjectId();
        } catch (WebClientResponseException ex) {
            var status = ex.getStatusCode();
            if (status.equals(HttpStatus.CONFLICT)) {
                throw new UserException(HttpStatus.BAD_REQUEST, "keycloak.users.uniqueEmail");
            } else {
                throw new UserException(HttpStatus.BAD_REQUEST, ex.getMessage());
            }
        }
    }

    private void sendRequiredActionsRequest(String userId) {
        long lifespanInSeconds = Duration.ofDays(appProperties.welcomeEmailLifespanDays).getSeconds();
        final String uri = appProperties.getKeycloakBaseUrl() +
                "/admin/realms/" + appProperties.getKeycloakRealm() + "/users/" +
                userId +
                "/execute-actions-email?" +
                "lifespan=" + lifespanInSeconds + "&client_id=" + appProperties.frontEndClientId +
                "&redirect_uri=" + appProperties.frontEndUrl;

        webClient.put()
                .uri(uri)
                .bodyValue(List.of("UPDATE_PASSWORD", "VERIFY_EMAIL"))
                .retrieve()
                .onStatus(HttpStatusCode::isError,
                        response -> Mono.error(new UserException(HttpStatus.INTERNAL_SERVER_ERROR,
                                "Could not send an invitation email to the created user.")))
                .toBodilessEntity()
                .block();
    }

    public void updateUser(String userId, UserDTO userDTO) {
        if (Objects.equals(userId, authContext.getSubject())) {
            throw new UserException(HttpStatus.BAD_REQUEST, "user.edit.yourself.forbidden");
        }
        updateUserDB(userId, userDTO);
        KeycloakUserDTO user = userMapper.mapToKeycloakUserDTO(userDTO);
        updateKeycloakUser(userId, KeycloakUserBaseDTO.from(user));
    }

    public void updateUser(String userId, KeycloakUserDTO user) {
        updateUserData(userId, user);
        updateKeycloakUser(userId, KeycloakUserBaseDTO.from(user));
    }

    private void updateUserDB(String userId, UserDTO userDTO) {
        UserData userData = get(UUID.fromString(userId));
        if (userData == null)
            return;

        userData.setPortStaffMember(userMapper.isPortStaffMember(userDTO.getRoles()));
        userData.setGivenName(userDTO.getFirstName());
        userData.setFamilyName(userDTO.getLastName());

        UUID currentCompanyId = SafeAccess.getOrNull(userData.getCompany(), Company::getBid);
        UUID newCompanyId = userDTO.getCompanyBid();
        if (currentCompanyId != newCompanyId) {
            Company company = companyRepository.findByBid(userDTO.getCompanyBid()).orElse(null);
            if (company == null && userDTO.getCompanyBid() != null) {
                throw new CompanyException(HttpStatus.BAD_REQUEST, "Company with the given ID does not exist.");
            }
            userData.setCompany(company);
        }
        userDataRepository.save(userData);
    }

    private void updateUserData(String userId, KeycloakUserDTO dto) {
        UserData userData = get(UUID.fromString(userId));
        if (userData == null)
            return;
        userData.setGivenName(dto.getFirstName());
        userData.setFamilyName(dto.getLastName());
        userDataRepository.save(userData);
    }

    private void updateKeycloakUser(String userId, KeycloakUserBaseDTO user) {
        webClient.put()
                .uri(appProperties.getKeycloakBaseUrl() + "/admin/realms/" + appProperties.getKeycloakRealm()
                        + "/users/" + userId)
                .bodyValue(user)
                .retrieve()
                .onStatus(HttpStatusCode::isError,
                        response -> Mono
                                .error(new UserException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not update user.")))
                .toBodilessEntity()
                .block();
    }

    @Transactional
    public void deleteUser(String bid) throws UserException {
        webClient.delete()
                .uri(appProperties.getKeycloakBaseUrl() + "/admin/realms/" + appProperties.getKeycloakRealm()
                        + "/users/" + bid)
                .retrieve()
                .onStatus(HttpStatusCode::isError,
                        response -> Mono
                                .error(new UserException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not update user.")))
                .bodyToMono(String.class)
                .block();

        userDataRepository.deleteByUserId(UUID.fromString(bid));
    }
}
