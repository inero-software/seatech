package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import pl.inero.seatech.costtype.boundary.controllers.dto.CostTypeCreationDTO;
import pl.inero.seatech.costtype.entity.CostCategory;

public class CostCategoryAndUnitsMatchValidator implements ConstraintValidator<CostCategoryAndUnitsMatch, CostTypeCreationDTO> {
    @Override
    public boolean isValid(CostTypeCreationDTO dto, ConstraintValidatorContext context) {

        if (dto.getType() == CostCategory.SERVICE) {
            return true;
        }
        else if (dto.getType() == CostCategory.SHIPPING_DUE) {
            if (dto.getUnits().isEmpty()) {
                return true;
            } else {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("{costtype.unitsinvalid.shippingdue}").addConstraintViolation();
                return false;
            }
        }
        else {
            if (dto.getUnits().size() == 1 && dto.getUnits().getFirst().getName().equals("ton")) {
                return true;
            } else {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("{costtype.units.invalid.commodity}").addConstraintViolation();
                return false;
            }
        }
    }
}
