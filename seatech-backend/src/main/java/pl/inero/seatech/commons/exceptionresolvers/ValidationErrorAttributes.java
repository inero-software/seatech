package pl.inero.seatech.commons.exceptionresolvers;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static pl.inero.seatech.commons.utils.MessageUtils.getMessageOrDefault;

@Component
@RequiredArgsConstructor
public class ValidationErrorAttributes extends DefaultErrorAttributes {

    private final MessageSource messageSource;

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest webRequest, ErrorAttributeOptions options) {
        Map<String, Object> errorAttributes = super.getErrorAttributes(webRequest, options);
        Throwable throwable = super.getError(webRequest);
        Locale locale = webRequest.getLocale();
        
        if (throwable instanceof ConstraintViolationException) {
            errorAttributes.put("errors", extractErrors((ConstraintViolationException) throwable));
        }
        
        if (throwable instanceof ResponseStatusException) {
            ResponseStatusException ex = (ResponseStatusException) throwable;
            String reason = ex.getReason();
            
            if (reason != null && !reason.isEmpty()) {
                // Translate the provided reason
                String translatedMessage = getMessageOrDefault(reason, reason, locale, messageSource);
                errorAttributes.put("message", translatedMessage);
            } else {
                // Provide a default translated message based on HTTP status
                String defaultMessageKey = getDefaultMessageKeyForStatus(ex.getStatusCode().value());
                String translatedMessage = getMessageOrDefault(defaultMessageKey, "error.no.message", locale, messageSource);
                errorAttributes.put("message", translatedMessage);
            }
        }
        
        // Handle cases where there's no exception but just an error message (e.g., from security filters)
        Object message = errorAttributes.get("message");
        if (message != null) {
            String messageStr = message.toString();
            // Check if it's the default "No message available" or empty/null
            if (messageStr.equals("No message available") || messageStr.isEmpty()) {
                Integer status = (Integer) errorAttributes.get("status");
                if (status != null) {
                    String defaultMessageKey = getDefaultMessageKeyForStatus(status);
                    String translatedMessage = getMessageOrDefault(defaultMessageKey, "error.no.message", locale, messageSource);
                    errorAttributes.put("message", translatedMessage);
                }
            } else {
                // Try to translate the existing message if it looks like a message key
                String translatedMessage = getMessageOrDefault(messageStr, messageStr, locale, messageSource);
                errorAttributes.put("message", translatedMessage);
            }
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

    private String getDefaultMessageKeyForStatus(int statusCode) {
        return switch (statusCode) {
            case 401 -> "error.unauthorized";
            case 403 -> "error.forbidden";
            default -> "error.no.message";
        };
    }
}

