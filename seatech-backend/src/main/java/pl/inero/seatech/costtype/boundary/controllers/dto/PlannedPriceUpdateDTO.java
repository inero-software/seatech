package pl.inero.seatech.costtype.boundary.controllers.dto;

import jakarta.validation.constraints.Min;
import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.costtype.control.validators.ValidIntervals;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;

@Data
@Builder
public class PlannedPriceUpdateDTO {
    private ZonedDateTime date;

    @Min(0)
    private BigDecimal price;

    @ValidIntervals
    private List<CostTypeIntervalDTO> intervals;
}
