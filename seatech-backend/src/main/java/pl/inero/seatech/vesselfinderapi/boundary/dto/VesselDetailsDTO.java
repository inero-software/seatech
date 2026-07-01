package pl.inero.seatech.vesselfinderapi.boundary.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.noa.entity.ShipType;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

// keep in sync with seatech-frontend/src/app/components/noa/models/form-models.ts ShipData
/**
 * Represents the response from resource server to the frontend.
 */
@Data
@Builder
public class VesselDetailsDTO {
    private String imo;
    private String vesselName;
    private String nationalityCode;
    private String ownerName;
    private BigDecimal maxDraftArrival;
    private BigDecimal maxDraftDeparture;
    private BigDecimal grossTonnage;
    private BigDecimal netTonnage;
    private BigDecimal deadweight;
    private String callSign;
    private String nextPort;
    private String nextPortCode;
    private String nextPortCountryCode;
    private BigDecimal length;
    private String shipType;
    private String shipTypeOther;

    /**
     * Can be additionally provided, when the Vesselfinder API returns the client port as the next port
     * and knows the ETA. Otherwise, it is null.
     */
    private ZonedDateTime eta;
}
