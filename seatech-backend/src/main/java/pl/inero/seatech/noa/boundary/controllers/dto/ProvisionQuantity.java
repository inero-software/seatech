package pl.inero.seatech.noa.boundary.controllers.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class ProvisionQuantity {
    private String unit;

    @NotNull
    private BigDecimal quantity;
}
