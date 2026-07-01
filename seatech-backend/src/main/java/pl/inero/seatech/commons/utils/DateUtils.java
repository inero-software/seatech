package pl.inero.seatech.commons.utils;

import jakarta.annotation.Nullable;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import pl.inero.seatech.commons.json.Formats;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import java.util.concurrent.TimeUnit;

import static java.lang.Integer.parseInt;
import static pl.inero.seatech.commons.json.Formats.WEEK_FIELDS;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class DateUtils {
    public static final long SECONDS_IN_DAY = TimeUnit.DAYS.toSeconds(1);

    public static Date toDate(LocalDateTime localDateTime) {
        return Date.from(localDateTime.atZone(CET()).toInstant());
    }

    public static ZoneId CET() {
        return ZoneId.of("Europe/Warsaw");
    }

    public static LocalDateTime stringToLocalDateTime(String time) {
        return stringToLocalDateTime(time, "dd.MM.yyyy HH:mm:ss");
    }

    public static LocalDateTime stringToLocalDateTime(String time, String pattern) {
        if (time.isEmpty()) {
            return null;
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
        return LocalDateTime.parse(time, formatter);
    }

    public static String formatDate(LocalDateTime date, String pattern) {
        return date.format(DateTimeFormatter.ofPattern(pattern));
    }

    public static String localDateToString(LocalDate date, String pattern) {
        return date.format(DateTimeFormatter.ofPattern(pattern));
    }

    public static String formatDate(LocalDateTime date) {
        String pattern = "yyyy-MM-dd HH:mm:ss";
        return formatDate(date, pattern);
    }

    public static LocalDate parseWeekOfYear(String weekOfYear) {
        return Formats.WEEK_FORMATTER.parse(weekOfYear, DateUtils::getLocalDateFromWeekBasedTemporal);
    }

    private static LocalDate getLocalDateFromWeekBasedTemporal(TemporalAccessor temp) {
        int weekNo = temp.get(WEEK_FIELDS.weekOfWeekBasedYear());
        int year = temp.get(WEEK_FIELDS.weekBasedYear());

        return LocalDate.now()
                .with(WEEK_FIELDS.weekBasedYear(), year)
                .with(WEEK_FIELDS.weekOfWeekBasedYear(), weekNo)
                .with(WEEK_FIELDS.dayOfWeek(), 1);
    }

    public static int getWeekOfTheYear(LocalDate date) {
        return date.get(WEEK_FIELDS.weekOfWeekBasedYear());
    }

    public static LocalDate getLocalDateBasedOnWeekOfTheYear(String dateWithWeek) {
        if (dateWithWeek == null || dateWithWeek.length() < 6) {
            return null;
        }
        try {
            int slashIndex = dateWithWeek.length() - 5;
            int weekNumber = parseInt(dateWithWeek.substring(0, slashIndex)) - 1;
            int year = parseInt(dateWithWeek.substring(slashIndex + 1));
            LocalDate date = LocalDate.of(year, 1, 1);
            date = date.with(TemporalAdjusters.dayOfWeekInMonth(weekNumber, DayOfWeek.MONDAY));
            return date;
        } catch (Exception e) {
            return null;
        }
    }

    public static LocalDateTime zonedToLocal(ZonedDateTime zonedDateTime, String zoneId) {
        if (zonedDateTime == null) {
            return null;
        }
        return zonedDateTime.withZoneSameInstant(ZoneId.of(zoneId)).toLocalDateTime();
    }

    public static ZonedDateTime localToZoned(LocalDateTime localDateTime, String zoneId) {
        if (localDateTime == null) {
            return null;
        }
        return localDateTime.atZone(ZoneId.of(zoneId));
    }

    /**
     * Returns the number of days between two LocalDateTime instances (rounding up).
     */
    public static int daysBetween(LocalDateTime from, LocalDateTime to) {
        if (from == null || to == null) {
            return 0;
        }
        return (int) ((Duration.between(from, to).toSeconds() + SECONDS_IN_DAY - 1) / SECONDS_IN_DAY);
    }

    /**
     * Returns the number of different dates the time interval covers. (inclusive of start and end dates)
     */
    public static int datesBetween(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return 0;
        }

        return (int) Math.abs(ChronoUnit.DAYS.between(from, to)) + 1;
    }

    public static boolean intervalsOverlap(
            @Nullable LocalDateTime start1, @Nullable LocalDateTime end1,
            @Nullable LocalDateTime start2, @Nullable LocalDateTime end2
    ) {
        LocalDateTime effectiveStart1 = (start1 != null) ? start1 : LocalDateTime.MIN;
        LocalDateTime effectiveStart2 = (start2 != null) ? start2 : LocalDateTime.MIN;

        LocalDateTime effectiveEnd1 = (end1 != null) ? end1 : LocalDateTime.MAX;
        LocalDateTime effectiveEnd2 = (end2 != null) ? end2 : LocalDateTime.MAX;

        return !effectiveStart1.isAfter(effectiveEnd2) && !effectiveStart2.isAfter(effectiveEnd1);
    }
}

