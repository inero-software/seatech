package pl.inero.seatech.quay.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.quay.boundary.controllers.dto.QuayDTO;
import pl.inero.seatech.quay.entity.Quay;

@Component
@RequiredArgsConstructor
@Validated
public class QuayMapper extends UniformDTOEntityMapper<Quay, QuayDTO, Void> {

    @Override
    protected QuayDTO mapToDTO(Quay entity, Void context) {
        return QuayDTO.builder()
                .name(entity.getQuayName())
                .bid(entity.getBid())
                .bollardsFrom(entity.getBollardsFrom())
                .bollardsTo(entity.getBollardsTo())
                .depth(entity.getDepth())
                .build();
    }

    @Override
    protected Quay mapToEntity(QuayDTO dto, Void context) {
        throw new UnsupportedOperationException();
    }
}
