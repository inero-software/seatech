package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.costtype.boundary.controllers.dto.ShippingDueRulesMultiplyByDTO;
import pl.inero.seatech.costtype.entity.ShippingDueRules;
import pl.inero.seatech.costtype.entity.ShippingDueRulesMultiplyBy;

@Component
@RequiredArgsConstructor
public class ShippingDueRulesMultiplyByMapper extends UniformDTOEntityMapper<ShippingDueRulesMultiplyBy, ShippingDueRulesMultiplyByDTO, ShippingDueRulesMultiplyByMapper.ShippingDueRulesMultiplyByMappingContext> {
    public record ShippingDueRulesMultiplyByMappingContext(ShippingDueRules shippingDueRules) {}


    @Override
    protected ShippingDueRulesMultiplyByDTO mapToDTO(ShippingDueRulesMultiplyBy entity, ShippingDueRulesMultiplyByMappingContext unused) {
        return ShippingDueRulesMultiplyByDTO.builder()
                .valueToMultiplyBy(entity.getValueToMultiplyBy())
                .valueOffset(entity.getValueOffset())
                .valueMinimum(entity.getValueMinimum())
                .build();
    }

    @Override
    protected ShippingDueRulesMultiplyBy mapToEntity(ShippingDueRulesMultiplyByDTO dto, ShippingDueRulesMultiplyByMappingContext context) {
        ShippingDueRulesMultiplyBy entity = new ShippingDueRulesMultiplyBy();
        entity.setValueToMultiplyBy(dto.getValueToMultiplyBy());
        entity.setValueOffset(dto.getValueOffset());
        entity.setValueMinimum(dto.getValueMinimum());
        entity.setShippingDueRules(context.shippingDueRules());
        return entity;
    }
}
