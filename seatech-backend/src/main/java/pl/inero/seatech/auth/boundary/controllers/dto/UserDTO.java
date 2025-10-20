package pl.inero.seatech.auth.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class UserDTO {
    private String bid;
    private String firstName;
    private String lastName;
    private String username;
    private String email;
    private boolean enabled;
    private List<String> roles;
    private String companyName;
    private UUID companyBid;
}
