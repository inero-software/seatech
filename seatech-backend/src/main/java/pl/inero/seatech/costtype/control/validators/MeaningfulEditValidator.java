package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeEditDTO;

public class MeaningfulEditValidator implements ConstraintValidator<MeaningfulEdit, CostTypeEditDTO> {
    @Override
    public boolean isValid(CostTypeEditDTO dto, ConstraintValidatorContext constraintValidatorContext) {
        return dto.getQuayBids() != null || dto.getPriceUpdate() != null || dto.getRules() != null;
    }
}
