package pl.inero.seatech.costtype.boundary.controllers.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;
import org.hibernate.validator.constraints.Length;
import pl.inero.seatech.costtype.control.validators.CostCategoryAndUnitsMatch;
import pl.inero.seatech.costtype.control.validators.ValidIntervals;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.IntervalsNoaField;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@CostCategoryAndUnitsMatch
public class CostTypeCreationDTO {
    @NotEmpty
    List<TranslationDTO> translations;

    @Min(0)
    private BigDecimal price;

    @NotNull
    @Length(min = 3, max = 3)
    private String currency;

    private IntervalsNoaField intervalsNoaField;

    @ValidIntervals
    private List<CostTypeIntervalDTO> intervals;

    @NotNull
    private List<UnitDTO> units;
    private List<String> quayBids;
    private CostCategory type;

    private ShippingDueRulesDTO shippingDueRules;
}
