package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.costtype.boundary.controllers.dto.ShippingDueRulesDTO;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.ShippingDueRules;

@Component
@RequiredArgsConstructor
public class ShippingDueRulesMapper extends UniformDTOEntityMapper<ShippingDueRules, ShippingDueRulesDTO, ShippingDueRulesMapper.ShippingDueRulesMappingContext> {
    private final ShippingDueRulesConditionMapper shippingDueRulesConditionMapper;
    private final ShippingDueRulesMultiplyByMapper shippingDueRulesMultiplyByMapper;

    public record ShippingDueRulesMappingContext(CostType costType){}

    @Override
    protected ShippingDueRulesDTO mapToDTO(ShippingDueRules entity, ShippingDueRulesMappingContext unused) {
        return ShippingDueRulesDTO.builder()
                .perNoa(entity.isPerNoa())
                .anyCondition(entity.isAnyCondition())
                .conditions(shippingDueRulesConditionMapper.mapToDTOList(entity.getConditions(), new ShippingDueRulesConditionMapper.ShippingDueRulesConditionMappingContext(entity)))
                .multipliers(shippingDueRulesMultiplyByMapper.mapToDTOList(entity.getMultipliers(), new ShippingDueRulesMultiplyByMapper.ShippingDueRulesMultiplyByMappingContext(entity)))
                .build();
    }

    @Override
    public ShippingDueRules mapToEntity(ShippingDueRulesDTO dto, ShippingDueRulesMappingContext context) {
        ShippingDueRules entity = new ShippingDueRules();
        entity.setPerNoa(dto.isPerNoa());
        entity.setAnyCondition(dto.isAnyCondition());
        entity.setConditions(shippingDueRulesConditionMapper.mapToEntityList(dto.getConditions(), new ShippingDueRulesConditionMapper.ShippingDueRulesConditionMappingContext(entity)));
        entity.setMultipliers(shippingDueRulesMultiplyByMapper.mapToEntityList(dto.getMultipliers(), new ShippingDueRulesMultiplyByMapper.ShippingDueRulesMultiplyByMappingContext(entity)));
        entity.setCostType(context.costType());
        return entity;
    }
}
