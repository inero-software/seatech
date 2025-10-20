package pl.inero.seatech.costtype.boundary.controllers.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ShippingDueRulesDTO {
    private boolean perNoa;
    private boolean anyCondition;
    private List<ShippingDueRulesConditionDTO> conditions;
    private List<ShippingDueRulesMultiplyByDTO> multipliers;
}
