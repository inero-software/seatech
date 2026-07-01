package pl.inero.seatech.costtype.control.validators;

import jakarta.validation.Constraint;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MeaningfulEditValidator.class)
public @interface MeaningfulEdit {
    String message() default "{costtype.edit.meaningful}";

    // Boilerplate
    Class<?>[] groups() default {};
    Class<?>[] payload() default {};
}
