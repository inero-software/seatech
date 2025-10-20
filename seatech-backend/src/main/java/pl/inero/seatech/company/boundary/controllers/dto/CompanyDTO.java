package pl.inero.seatech.company.boundary.controllers.dto;

import java.util.UUID;

public record CompanyDTO(UUID bid, String name, String emailAddress) {
}
