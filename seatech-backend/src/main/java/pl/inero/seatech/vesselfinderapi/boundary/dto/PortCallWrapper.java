package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PortCallWrapper {
    @JsonProperty("PORTCALL")
    PortCallDTO portCall;
}
