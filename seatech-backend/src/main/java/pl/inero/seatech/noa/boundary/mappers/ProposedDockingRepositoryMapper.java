package pl.inero.seatech.noa.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.noa.boundary.controllers.dto.ProposedDockingPositionDTO;
import pl.inero.seatech.noa.control.repositories.EntryRepository;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.ProposedDockingPosition;

@Component
@RequiredArgsConstructor
public class ProposedDockingRepositoryMapper extends UniformDTOEntityMapper<ProposedDockingPosition, ProposedDockingPositionDTO, ProposedDockingRepositoryMapper.ProposedDockingPositionMappingContext> {

    private final EntryRepository entryRepository;

    public record ProposedDockingPositionMappingContext(Integer entryId) {
    }


    @Override
    protected ProposedDockingPositionDTO mapToDTO(ProposedDockingPosition entity, ProposedDockingPositionMappingContext context) {
        if (entity == null) {
            return null;
        }
        return ProposedDockingPositionDTO.builder()
                .width(entity.getWidth())
                .height(entity.getHeight())
                .x(entity.getX())
                .y(entity.getY())
                .rotation(entity.getRotation())
                .build();
    }

    @Override
    public ProposedDockingPosition mapToEntity(ProposedDockingPositionDTO dto, ProposedDockingPositionMappingContext context) {
        if (dto == null) {
            return null;
        }
        ProposedDockingPosition entity = new ProposedDockingPosition();
        Entry entry = entryRepository.findById(context.entryId).orElseThrow();
        entity.setEntry(entry);
        entity.setWidth(dto.getWidth());
        entity.setHeight(dto.getHeight());
        entity.setX(dto.getX());
        entity.setY(dto.getY());
        entity.setRotation(dto.getRotation());
        return entity;
    }
}
