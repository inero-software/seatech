package pl.inero.seatech.noa.boundary.controllers.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class ProvisionDTO {
    @NotNull
    private UUID costTypeBid;

    @NotNull
    @Size(min = 1)
    private List<ProvisionQuantity> quantities;
    private String recipient;
    private CommodityDirection commodityDirection;
}
