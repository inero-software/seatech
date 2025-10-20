package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import pl.inero.seatech.costtype.boundary.controllers.dto.ShippingDueRulesConditionDTO;
import pl.inero.seatech.costtype.entity.ShippingDueRuleOperation;
import pl.inero.seatech.costtype.entity.ShippingDueRuleValueToCheck;

public class ValidShippingDueRulesConditionValidator implements ConstraintValidator<ValidShippingDueRulesCondition, ShippingDueRulesConditionDTO> {

    @Override
    public boolean isValid(ShippingDueRulesConditionDTO dto, ConstraintValidatorContext constraintValidatorContext) {
        if (dto.getValueToCheck() == ShippingDueRuleValueToCheck.SHIP_TYPE) {
            if (dto.getStrValueToCompare() == null || dto.getNumValueToCompare() != null) {
                return false;
            }

            return dto.getOperation() == ShippingDueRuleOperation.EQUAL;
        }
        else {
            return dto.getNumValueToCompare() != null && dto.getStrValueToCompare() == null;
        }
    }
}
