package pl.inero.seatech.noa.boundary.controllers.dto;

// keep in sync with seatech-frontend/src/app/components/noa/models/form-models.ts NoaFormData

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import pl.inero.seatech.noa.entity.NoaState;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * NoA DTO (Data Transfer Object)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoaDTO {

    private UUID bid;

    private String berthNumber;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss[.SSS]'Z'")
    private LocalDateTime updatedAt;

    /**
     * Entries
     */
    @Builder.Default
    @NotNull
    @Size(min = 1)
    @Valid
    private List<EntryDTO> entries = new ArrayList<>();

    /**
     * Ship details
     */
    @NotNull
    @Valid
    private ShipDTO ship;

    private String monthlyCallDue;

    private boolean multipleEntry;

    private String companyName;

    public EntryDTO getFirstEntry() {
        if (entries != null && !entries.isEmpty()) {
            return entries.getFirst();
        }
        return null;
    }
}
