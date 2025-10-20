package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeIntervalDTO;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.CostTypeInterval;

@Component
@RequiredArgsConstructor
public class CostTypeIntervalMapper extends UniformDTOEntityMapper<CostTypeInterval, CostTypeIntervalDTO, CostTypeIntervalMapper.CostTypeIntervalMapperMappingContext> {
    protected record CostTypeIntervalMapperMappingContext(CostType costType) {}

    @Override
    protected CostTypeIntervalDTO mapToDTO(CostTypeInterval entity, CostTypeIntervalMapperMappingContext unused) {
        return CostTypeIntervalDTO.builder()
                .from(entity.getFromValue())
                .to(entity.getToValue())
                .price(entity.getPrice())
                .build();
    }

    @Override
    protected CostTypeInterval mapToEntity(CostTypeIntervalDTO dto, CostTypeIntervalMapperMappingContext context) {
        CostTypeInterval costTypeInterval = new CostTypeInterval();

        costTypeInterval.setFromValue(dto.getFrom());
        costTypeInterval.setToValue(dto.getTo());
        costTypeInterval.setPrice(dto.getPrice());
        costTypeInterval.setCostType(context.costType());

        return costTypeInterval;
    }
}
