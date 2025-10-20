package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CostTypeIntervalDTO {
    private BigDecimal from;
    private BigDecimal to;
    private BigDecimal price;
}
