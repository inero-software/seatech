package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.costtype.boundary.controllers.dto.ShippingDueRulesConditionDTO;
import pl.inero.seatech.costtype.entity.ShippingDueRules;
import pl.inero.seatech.costtype.entity.ShippingDueRulesCondition;

@Component
@RequiredArgsConstructor
public class ShippingDueRulesConditionMapper extends UniformDTOEntityMapper<ShippingDueRulesCondition, ShippingDueRulesConditionDTO, ShippingDueRulesConditionMapper.ShippingDueRulesConditionMappingContext> {
    public record ShippingDueRulesConditionMappingContext(ShippingDueRules shippingDueRules) {}

    @Override
    protected ShippingDueRulesConditionDTO mapToDTO(ShippingDueRulesCondition entity, ShippingDueRulesConditionMappingContext unused) {
        return ShippingDueRulesConditionDTO.builder()
                .valueToCheck(entity.getValueToCheck())
                .numValueToCompare(entity.getNumValueToCompare())
                .strValueToCompare(entity.getStrValueToCompare())
                .operation(entity.getOperation())
                .build();
    }

    @Override
    protected ShippingDueRulesCondition mapToEntity(ShippingDueRulesConditionDTO dto, ShippingDueRulesConditionMappingContext context) {
        ShippingDueRulesCondition entity = new ShippingDueRulesCondition();
        entity.setValueToCheck(dto.getValueToCheck());
        entity.setNumValueToCompare(dto.getNumValueToCompare());
        entity.setStrValueToCompare(dto.getStrValueToCompare());
        entity.setOperation(dto.getOperation());
        entity.setShippingDueRules(context.shippingDueRules());
        return entity;
    }
}
