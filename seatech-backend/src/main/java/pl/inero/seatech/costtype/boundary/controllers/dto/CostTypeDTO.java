package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.costtype.entity.CostCategory;
import pl.inero.seatech.costtype.entity.CostTypeTag;
import pl.inero.seatech.costtype.entity.IntervalsNoaField;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class CostTypeDTO {
    private UUID bid;
    private String name;
    private String description;
    private BigDecimal price;
    private String currency;
    private IntervalsNoaField intervalsNoaField;
    private List<CostTypeIntervalDTO> intervals;
    private List<UnitDTO> units;
    private String unit;
    private List<String> quayBids;
    private CostCategory type;
    private CostTypeTag tag;
    private PlannedPriceUpdateDTO plannedPriceUpdate;
    private Boolean disabled;
    private ShippingDueRulesDTO shippingDueRules;
}
