package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;
import lombok.Data;

/**
 * Represents the response from the Vesselfinder API. It contains a list of vessels with AIS and MASTERDATA json objects.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VesselDTO {
    @JsonProperty("AIS")
    @Nullable
    private AisDTO aisDTO;

    @JsonProperty("MASTERDATA")
    private MasterDTO masterDTO;
}
