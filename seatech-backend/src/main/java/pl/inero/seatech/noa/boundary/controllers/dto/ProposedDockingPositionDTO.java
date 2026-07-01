package pl.inero.seatech.noa.boundary.controllers.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProposedDockingPositionDTO {
    private BigDecimal width;
    private BigDecimal height;
    private BigDecimal x;
    private BigDecimal y;
    private BigDecimal rotation;
}
