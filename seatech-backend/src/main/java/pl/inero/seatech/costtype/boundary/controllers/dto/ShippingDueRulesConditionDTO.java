package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;
import pl.inero.seatech.costtype.control.validators.ValidShippingDueRulesCondition;
import pl.inero.seatech.costtype.entity.ShippingDueRuleOperation;
import pl.inero.seatech.costtype.entity.ShippingDueRuleValueToCheck;

import java.math.BigDecimal;

@Data
@Builder
@ValidShippingDueRulesCondition
public class ShippingDueRulesConditionDTO {
    private ShippingDueRuleValueToCheck valueToCheck;
    private BigDecimal numValueToCompare;
    private String strValueToCompare;
    private ShippingDueRuleOperation operation;
}
