package pl.inero.seatech.web.boundary.controllers.dto;

import jakarta.validation.constraints.NotEmpty;

public record ContactUsRequest(String name, String email, @NotEmpty String message) {
}
