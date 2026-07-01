package pl.inero.seatech.auth.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.keycloak.common.util.MultivaluedHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import pl.inero.seatech.auth.boundary.controllers.dto.KeycloakUserDTO;
import pl.inero.seatech.auth.boundary.controllers.dto.UserDTO;
import pl.inero.seatech.auth.entity.Attributes;
import pl.inero.seatech.auth.entity.Roles;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.company.boundary.exceptions.CompanyException;
import pl.inero.seatech.company.control.repositories.CompanyRepository;
import pl.inero.seatech.company.entity.Company;

import java.util.*;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final CompanyRepository companyRepository;

    @Value("${keycloak.resource}")
    private String resourceServerClientId;

    private Integer getCompanyId(KeycloakUserDTO user) {
        try {
            return Integer.parseInt(user.getFirstAttribute(Attributes.COMPANY_ATTRIBUTE_KEY));
        } catch (Exception ignored) {
            return null;
        }
    }

    private Company getUserCompany(KeycloakUserDTO user, List<Company> companies) {
        Integer companyId = getCompanyId(user);
        if (companyId == null) return null;
        return companies != null ?
                companies.stream().filter(c -> c.getId() == companyId).findFirst().orElse(null) :
                companyRepository.findById(companyId).orElse(null);
    }

    public List<String> getUserRoles(KeycloakUserDTO user) {
        try {
            return user.getClientRoles().get(resourceServerClientId);
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }

    private List<Company> getUsersCompanies(List<KeycloakUserDTO> users) {
        List<Integer> companyIds = users.stream().map(this::getCompanyId).filter(Objects::nonNull).distinct().toList();
        return companyRepository.findAllById(companyIds);
    }

    public List<UserDTO> mapToUserDTOs(List<KeycloakUserDTO> users) {
        List<Company> companies = getUsersCompanies(users);
        return users.stream()
                .map(user -> mapToUserDTO(user, companies))
                .toList();
    }

    private MultivaluedHashMap<String, String> mapUserAttributes(UserDTO user) throws CompanyException {
        MultivaluedHashMap<String, String> attributes = new MultivaluedHashMap<>();
        if (user.getCompanyBid() != null) {
            Company company = companyRepository.findByBid(user.getCompanyBid()).orElseThrow(() -> new CompanyException(HttpStatus.NOT_FOUND, "company.notfound"));
            attributes.add(Attributes.COMPANY_ATTRIBUTE_KEY, String.valueOf(company.getId()));
        }
        return attributes;
    }

    private MultivaluedHashMap<String, String> mapUserRoles(UserDTO user) {
        MultivaluedHashMap<String, String> rolesMap = new MultivaluedHashMap<>();
        if (user.getRoles() != null) {
            rolesMap.put(resourceServerClientId, user.getRoles());
        }
        return rolesMap;
    }

    public KeycloakUserDTO mapToKeycloakUserDTO(UserDTO user) {
        return KeycloakUserDTO.builder()
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .username(user.getUsername())
                .enabled(user.isEnabled())
                .attributes(mapUserAttributes(user))
                .clientRoles(mapUserRoles(user))
                .build();
    }

    public boolean isPortStaffMember(List<String> roles) {
        return roles != null && (roles.contains(Roles.PORT_COORDINATOR) || roles.contains(Roles.PORT_CONTROLLER));
    }

    public UserData mapToUserData(String userId, UserDTO userDTO) {
        Company company = companyRepository.findByBid(userDTO.getCompanyBid()).orElse(null);
        return new UserData(
                UUID.fromString(userId),
                userDTO.getFirstName(),
                userDTO.getLastName(),
                company,
                isPortStaffMember(userDTO.getRoles())
        );
    }

    /**
     * Maps KeycloakUserDTO to UserDTO.
     *
     * @param user      DTO to map
     * @param companies List of companies to get the company name from. If null, the company will be retrieved from the database.
     * @return Mapped UserDTO
     */
    public UserDTO mapToUserDTO(KeycloakUserDTO user, List<Company> companies) {
        Company company = getUserCompany(user, companies);
        return UserDTO.builder()
                .bid(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .username(user.getUsername())
                .enabled(user.getEnabled())
                .roles(getUserRoles(user))
                .companyName(SafeAccess.getOrNull(company, Company::getName))
                .companyBid(SafeAccess.getOrNull(company, Company::getBid))
                .build();
    }
}
