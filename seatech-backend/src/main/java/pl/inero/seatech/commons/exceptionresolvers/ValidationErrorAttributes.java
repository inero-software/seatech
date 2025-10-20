package pl.inero.seatech.commons.exceptionresolvers;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ValidationErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest webRequest, ErrorAttributeOptions options) {
        Map<String, Object> errorAttributes = super.getErrorAttributes(webRequest, options);
        Throwable throwable = super.getError(webRequest);
        if (throwable instanceof ConstraintViolationException) {
            errorAttributes.put("errors", extractErrors((ConstraintViolationException) throwable));
        }

        return errorAttributes;
    }

    private List<Map<String, String>> extractErrors(ConstraintViolationException ex) {
        var errors = new ArrayList<Map<String, String>>();

        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            var error = new HashMap<String, String>();
            error.put("defaultMessage", violation.getMessage());
            error.put("field", violation.getPropertyPath().toString());
            errors.add(error);
        }

        return errors;
    }
}

