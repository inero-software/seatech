package pl.inero.seatech.auth.boundary.controllers.dto;

import lombok.Data;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;
import org.keycloak.common.util.MultivaluedHashMap;
import pl.inero.seatech.commons.utils.SafeAccess;

@Data
@SuperBuilder
@Jacksonized
public class KeycloakUserBaseDTO {
    private String email;
    private String firstName;
    private String lastName;
    private MultivaluedHashMap<String, String> attributes;
    private MultivaluedHashMap<String, String> clientRoles;

    public static KeycloakUserBaseDTO from(KeycloakUserDTO user) {
        return KeycloakUserBaseDTO.builder()
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .clientRoles(user.getClientRoles())
                .attributes(user.getAttributes())
                .build();
    }

    public String getFirstAttribute(String name) {
        return SafeAccess.getOrNull(attributes, attr -> attr.getFirst(name));
    }

    public void setAttribute(String name, String value) {
        if (attributes == null) {
            attributes = new MultivaluedHashMap<>();
        }
        attributes.putSingle(name, value);
    }
}
