package pl.inero.seatech.commons.utils;

import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public class MessageUtils {

    public static String getMessageOrDefault(String key, String defaultValue, Locale locale, MessageSource messageSource) {
        try {
            return messageSource.getMessage(key, null, locale);
        } catch (NoSuchMessageException e) {
            return defaultValue;
        }
    }

    public static String getMessageOrDefault(String key, String defaultValue, String locale, MessageSource messageSource) {
        try {
            Locale loc = Locale.forLanguageTag(locale);
            return messageSource.getMessage(key, null, loc);
        } catch (NoSuchMessageException e) {
            return defaultValue;
        }
    }

    public static String translateSubstrings(String input, Locale locale, MessageSource messageSource) {
        return Arrays.stream(input.split("(?<=\\s)|(?=\\s)"))
                .map(token -> token.isBlank() ? token
                        : getMessageOrDefault(token, token, locale, messageSource))
                .collect(Collectors.joining());
    }
}
