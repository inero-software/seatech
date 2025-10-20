package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeIntervalDTO;
import pl.inero.seatech.costtype.boundary.controllers.dto.PlannedPriceUpdateDTO;
import pl.inero.seatech.costtype.entity.CostType;
import pl.inero.seatech.costtype.entity.PlannedPriceUpdate;
import pl.inero.seatech.costtype.entity.PlannedPriceUpdateInterval;


@Component
@RequiredArgsConstructor
public class PlannedPriceMapper extends UniformDTOEntityMapper<PlannedPriceUpdate, PlannedPriceUpdateDTO, PlannedPriceMapper.PlannedPriceUpdateMappingContext> {

    protected record PlannedPriceUpdateMappingContext(CostType costType, String zoneId) {
    }

    @Override
    protected PlannedPriceUpdateDTO mapToDTO(PlannedPriceUpdate entity, PlannedPriceUpdateMappingContext context) {
        return PlannedPriceUpdateDTO.builder()
                .date(DateUtils.localToZoned(entity.getDate(), context.zoneId()))
                .price(entity.getPrice())
                .intervals(
                        entity.getIntervals() == null ? null :
                                entity.getIntervals().stream()
                                        .map(interval ->
                                                CostTypeIntervalDTO.builder()
                                                    .from(interval.getFromValue())
                                                    .to(interval.getToValue())
                                                    .price(interval.getPrice())
                                                    .build())
                                        .toList()
                )
                .build();
    }

    @Override
    protected PlannedPriceUpdate mapToEntity(PlannedPriceUpdateDTO dto, PlannedPriceUpdateMappingContext context) {
        PlannedPriceUpdate ppu = new PlannedPriceUpdate(
                DateUtils.zonedToLocal(dto.getDate(), context.zoneId()),
                dto.getPrice(),
                context.costType()
        );

        if (dto.getIntervals() != null) {
            ppu.setIntervals(
                    dto.getIntervals().stream()
                            .map(interval -> new PlannedPriceUpdateInterval(
                                    interval.getFrom(),
                                    interval.getTo(),
                                    interval.getPrice(),
                                    ppu
                            ))
                            .toList()
            );
        }

        return ppu;
    }
}
