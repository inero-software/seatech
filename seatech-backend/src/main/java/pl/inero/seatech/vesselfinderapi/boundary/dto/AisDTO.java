package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AisDTO {
    @JsonProperty("NAME")
    private String name;

    @JsonProperty("CALLSIGN")
    private String callsign;

    @JsonProperty("DRAUGHT")
    private BigDecimal draft;

    @JsonProperty("LOCODE")
    private String destinationLocode;

    @JsonProperty("ETA")
    private String eta;
}
