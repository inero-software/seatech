package pl.inero.seatech.noa.control.validators;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ImoValidator.class)
public @interface Imo {
    String message() default "Invalid IMO number";

    // Boilerplate
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
