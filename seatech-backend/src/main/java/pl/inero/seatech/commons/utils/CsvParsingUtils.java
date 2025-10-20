package pl.inero.seatech.commons.utils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import org.apache.commons.io.IOUtils;

public class CsvParsingUtils {

    private static String readCsvFile(String path) throws IOException {
        try {
            InputStream companiesStream = CsvParsingUtils.class.getClassLoader().getResourceAsStream(path);
            if(companiesStream == null) {
                throw new RuntimeException("File not found: " + path);
            }
            return IOUtils.toString(companiesStream, StandardCharsets.UTF_8);
        }
        catch(Exception e) {
            throw new RuntimeException("Error reading file: " + path, e);
        }
    }

    private static List<String[]> splitCsv(String csv) {
        return csv.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .map(line -> Arrays.stream(line.split(";", -1))
                        .map(String::trim)
                        .toArray(String[]::new))
                .toList();
    }

    private static <T> Stream<T> validateAndMap(String[] parts, int rowWidth, Function<String[], Stream<T>> mapper, String path) {
        if (parts.length != rowWidth) {
            throw new RuntimeException("Invalid initial data in " + path + ": " + Arrays.toString(parts));
        }
        try {
            return mapper.apply(parts);
        } catch (Exception e) {
            throw new RuntimeException("Invalid initial data in " + path + ": " + Arrays.toString(parts), e);
        }
    }

    public static <T> List<T> loadCsvFlat(String path, int rowWidth, Function<String[], Stream<T>> mapper) throws IOException {
        String csv = readCsvFile(path);
        List<T> result = new ArrayList<>();
        for (String[] parts : splitCsv(csv)) {
            validateAndMap(parts, rowWidth, mapper, path).forEachOrdered(result::add);
        }
        return result;
    }

    public static <T> List<T> loadCsv(String path, int rowWidth, Function<String[], T> mapper) throws IOException {
        return loadCsvFlat(path, rowWidth, parts -> Stream.of(mapper.apply(parts)));
    }
}
