package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.Constraint;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidIntervalsValidator.class)
public @interface ValidIntervals {
    String message() default "Some intervals are flipped or overlapping.";

    // Boilerplate
    Class<?>[] groups() default {};
    Class<?>[] payload() default {};
}
