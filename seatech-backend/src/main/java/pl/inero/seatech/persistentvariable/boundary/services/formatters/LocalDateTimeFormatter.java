package pl.inero.seatech.persistentvariable.boundary.services.formatters;

import org.jetbrains.annotations.NotNull;
import org.springframework.format.Formatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class LocalDateTimeFormatter implements Formatter<LocalDateTime> {
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @NotNull
    @Override
    public LocalDateTime parse(@NotNull String text, @NotNull Locale locale) {
        return LocalDateTime.parse(text, formatter);
    }

    @NotNull
    @Override
    public String print(@NotNull LocalDateTime datetime, @NotNull Locale locale) {
        return datetime.format(formatter);
    }
}
