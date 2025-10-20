package pl.inero.seatech.costtype.boundary.mappers;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import pl.inero.seatech.commons.UniformDTOEntityMapper;
import pl.inero.seatech.costtype.boundary.controllers.dto.TranslationDTO;
import pl.inero.seatech.costtype.entity.Translation;

@Component
@RequiredArgsConstructor
public class TranslationMapper extends UniformDTOEntityMapper<Translation, TranslationDTO, Void> {

    @Override
    protected TranslationDTO mapToDTO(Translation entity, Void context) {
        return TranslationDTO.builder()
                .name(entity.getName())
                .description(entity.getDescription())
                .locale(entity.getLocale())
                .build();
    }

    @Override
    public Translation mapToEntity(TranslationDTO dto, Void context) {
        return new Translation(
                dto.getName(),
                dto.getDescription(),
                dto.getLocale(),
                null
        );

    }
}
