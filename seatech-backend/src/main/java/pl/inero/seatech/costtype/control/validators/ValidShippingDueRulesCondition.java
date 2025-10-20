package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.Constraint;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidShippingDueRulesConditionValidator.class)
public @interface ValidShippingDueRulesCondition {
    String message() default "Value to check type doesn't match value to compare.";

    // Boilerplate
    Class<?>[] groups() default {};
    Class<?>[] payload() default {};
}
