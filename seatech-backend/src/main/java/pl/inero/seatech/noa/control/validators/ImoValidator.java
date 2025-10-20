package pl.inero.seatech.noa.control.validators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ImoValidator implements ConstraintValidator<Imo, String> {
    @Override
    public void initialize(Imo constraintAnnotation) {
        ConstraintValidator.super.initialize(constraintAnnotation);
    }

    @Override
    public boolean isValid(String s, ConstraintValidatorContext constraintValidatorContext) {
        if(s == null || s.length() != 7) {
            return false;
        }

        int sum = 0;
        for(int i = 0; i < 6; i++) {
            int digit = s.charAt(i) - '0';
            if(digit < 0 || digit > 9) {
                return false;
            }
            sum += digit * (7 - i);
        }

        int checkDigit = s.charAt(6) - '0';
        return sum % 10 == checkDigit;
    }
}
