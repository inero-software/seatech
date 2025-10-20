package pl.inero.seatech.costtype.boundary.controllers.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Builder;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

@Data
@Builder
public class TranslationDTO {
    @NotEmpty
    String name;

    @NotEmpty
    String description;

    @Length(min = 2, max = 2)
    String locale;
}
