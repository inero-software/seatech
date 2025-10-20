package pl.inero.seatech.generator.boundary.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class TimeGeneratorService {
    private final Random rand = new Random();

    void randomizeOfficeTime(LocalDateTime time) {
        time
                .withHour(rand.nextInt(8, 17))
                .withMinute(rand.nextInt(0, 59))
                .withSecond(rand.nextInt(0, 59));
    }

    void randomizeTime(LocalDateTime time) {
        time
                .withHour(rand.nextInt(0, 23))
                .withMinute(rand.nextInt(0, 59))
                .withSecond(rand.nextInt(0, 59));
    }

    LocalDateTime lerp(LocalDateTime a, LocalDateTime b, float t) {
        return a.plusSeconds((long)((b.toEpochSecond(ZoneOffset.ofHours(0)) - a.toEpochSecond(ZoneOffset.ofHours(0))) * t));
    }

    DurationRelation compareTimeToDuration(LocalDateTime a, LocalDateTime start, LocalDateTime end) {
        if(start == null || a.isBefore(start)) {
            return DurationRelation.BEFORE;
        }
        if(end == null || a.isAfter(end)) {
            return DurationRelation.AFTER;
        }
        return DurationRelation.DURING;
    }

    LocalDateTime randomOffset(LocalDateTime time, int hours) {
        return time.plusHours(rand.nextInt(-hours, hours)).plusMinutes(rand.nextInt(-30, 30));
    }
}
