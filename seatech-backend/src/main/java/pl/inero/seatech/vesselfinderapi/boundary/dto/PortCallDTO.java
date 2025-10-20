package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PortCallDTO {
    @JsonProperty("IMO")
    private String imo;

    @JsonProperty("EVENT")
    private EventType event;

    @JsonProperty("TIMESTAMP")
    private String timestamp;
}
