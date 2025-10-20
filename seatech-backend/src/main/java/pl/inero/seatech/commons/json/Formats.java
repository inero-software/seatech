package pl.inero.seatech.commons.json;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.WeekFields;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Formats {
    public static final String TIME_FORMAT = "HH:mm:ss";

    public static final WeekFields WEEK_FIELDS = WeekFields.of(DayOfWeek.MONDAY, 1);

    public static final DateTimeFormatter WEEK_FORMATTER = new DateTimeFormatterBuilder()
            .appendValue(WEEK_FIELDS.weekOfWeekBasedYear())
            .appendLiteral('/')
            .appendValue(WEEK_FIELDS.weekBasedYear()).toFormatter();
}

