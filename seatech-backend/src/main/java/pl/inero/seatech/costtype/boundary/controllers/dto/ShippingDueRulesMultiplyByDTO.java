package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.costtype.entity.ShippingDueRuleValueToMultiply;

import java.math.BigDecimal;

@Data
@Builder
public class ShippingDueRulesMultiplyByDTO {
    private ShippingDueRuleValueToMultiply valueToMultiplyBy;
    private BigDecimal valueOffset;
    private BigDecimal valueMinimum;
}
