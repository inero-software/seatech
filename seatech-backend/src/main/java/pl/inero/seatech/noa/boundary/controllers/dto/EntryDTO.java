package pl.inero.seatech.noa.boundary.controllers.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.Length;
import pl.inero.seatech.noa.entity.NoaState;
import pl.inero.seatech.pricecalc.dto.InvoiceDues;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Entry DTO (Data Transfer Object)
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EntryDTO {
    private UUID noaBid;

    private UUID bid;

    @NotNull
    private ZonedDateTime eta;

    private ZonedDateTime etd;

    private ZonedDateTime aisArrival;
    private ZonedDateTime aisDeparture;

    private BigDecimal maxDraftArrival;

    private BigDecimal maxDraftDeparture;

    private boolean completed;

    private String berthNumber;

    @Length(max = 255)
    private String nextPort;

    @Length(max = 3)
    private String nextPortCountryCode;

    @Length(max = 10)
    private String nextPortCode;

    @Length(max = 255)
    private String lastPort;

    @Length(max = 3)
    private String lastPortCountryCode;

    @Length(max = 10)
    private String lastPortCode;

    @Length(min = 1, max = 255)
    private String purpose;

    private String cargoOperations; // Must be one of the values from CargoOperations entity

    private String cargoOperationsNotes;

    private String remarks;

    private InvoiceDues invoiceDues;

    /**
     * quays and bollard numbers
     */
    private UUID quayBid;
    private Integer bollardFrom;
    private Integer bollardTo;

    @NotNull
    @Valid
    private List<ProvisionDTO> provisions;

    private NoaState state;

    private String rejectionComment;

    private UUID issuer;
    private String issuerFullName;
    private boolean issuerPortStaffMember;
    private Integer companyId;
    private ProposedDockingPositionDTO proposedDockingPosition;

    // Optional map screenshot to include in email notifications
    // This field is not persisted, only used for email attachments
    private byte[] mapScreenshot;

    public ZonedDateTime getEffectiveArrival() {
        return aisArrival != null ? aisArrival : eta;
    }

    public ZonedDateTime getEffectiveDeparture() {
        return aisDeparture != null ? aisDeparture : etd;
    }
}
