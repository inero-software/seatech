package pl.inero.seatech.noa.boundary.services;

import jakarta.annotation.PostConstruct;
import lombok.extern.java.Log;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import pl.inero.seatech.noa.boundary.controllers.dto.PortCodeDTO;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

@Service
@Log
public class PortCodeService {

    private static final String PORT_CODES_CSV = "static/public/Port_Codes.csv";
    private static final int COUNTRY_CODE_LENGTH = 2;

    private record PortEntry(String code, String name) {
        String countryCode() {
            return code.substring(0, Math.min(COUNTRY_CODE_LENGTH, code.length()));
        }
    }

    private final List<PortEntry> portEntries = new ArrayList<>();

    @PostConstruct
    public void init() {
        try (BufferedReader reader = openCsvReader()) {
            reader.lines()
                    .skip(1) // skip header
                    .map(line -> line.split(";", -1))
                    .filter(parts -> parts.length >= 2)
                    .map(parts -> new PortEntry(parts[0].trim(), parts[1].trim()))
                    .filter(entry -> !StringUtils.isBlank(entry.code()) && !StringUtils.isBlank(entry.name()))
                    .forEach(portEntries::add);
        } catch (IOException e) {
            log.severe("Failed to load " + PORT_CODES_CSV + ": " + e.getMessage());
        }
    }

    public List<PortCodeDTO> searchByName(String name) {
        String lowerQuery = normalize(name.toLowerCase());
        return portEntries.stream()
                .filter(p -> normalize(p.name().toLowerCase()).contains(lowerQuery))
                .map(p -> new PortCodeDTO(p.code(), p.countryCode(), p.name()))
                .distinct()
                .toList();
    }

    /**
     * Normalizes a string by replacing characters with diacritics with their ASCII equivalents.
     * Uses NFD Unicode decomposition to strip combining marks (e.g. ą→a, ę→e, ś→s).
     * ł/Ł are handled manually as they do not decompose in Unicode.
     */
    private static String normalize(String input) {
        String replaced = input.replace('ł', 'l').replace('Ł', 'L');
        return Normalizer.normalize(replaced, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}", "");
    }

    private BufferedReader openCsvReader() throws IOException {
        var resource = new ClassPathResource(PORT_CODES_CSV);
        return new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
    }
}

