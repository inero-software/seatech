package pl.inero.seatech.constants.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ServerConfig {
    private String portContactEmail;

    private ServerFeatures features;
}
