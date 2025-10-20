package pl.inero.seatech.commons.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.util.Arrays;


public class DurationDeserializer extends JsonDeserializer<Duration> {
    @Override
    public Duration deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException {
        String text = jsonParser.getText();
        try {
            double ret = Double.parseDouble(text);
            return Duration.ofMinutes((long) ret);
        } catch (NumberFormatException ignored) {
        }

        try {
            return Duration.parse(text);
        } catch (DateTimeParseException ignored) {
        }

        String[] parts = Arrays.stream(text.split(":")).filter(s -> !"".equals(s)).toArray(String[]::new);
        if (parts.length < 2) {
            throw new IOException("Unable to parse Duration. Number of ':' separated parts is smaller than 2");
        }

        long hours = Long.parseLong(parts[0]);
        long minutes = Long.parseLong(parts[1]);

        return Duration.ofHours(hours).plusMinutes(minutes);
    }
}

