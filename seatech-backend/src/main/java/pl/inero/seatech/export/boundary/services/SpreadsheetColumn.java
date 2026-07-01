package pl.inero.seatech.export.boundary.services;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import pl.inero.seatech.commons.utils.DateUtils;
import pl.inero.seatech.noa.entity.Entry;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.function.Function;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SpreadsheetColumn {
    /**
     * Column header
     */
    private final String header;


    /**
     * Function to extract cell value from Entry
     */
    private final Function<Entry, ?> cellValueExtractor;

    /**
     * Whether this value is shared by entries in the same NoA. WARNING: if true, it is assumed that all entries
     * evaluate to the same value for this column. The value will be only included for the last entry of the NoA.
     */
    private final boolean sharedByNoa;

    public static SpreadsheetColumn ofString(String header, Function<Entry, String> extractor, boolean sharedByNoa) {
        return new SpreadsheetColumn(header, extractor, sharedByNoa);
    }

    public static SpreadsheetColumn ofEnum(String header, Function<Entry, Enum<?>> extractor, boolean sharedByNoa) {
        return new SpreadsheetColumn(
                header,
                entry -> {
                        Enum<?> enumValue = extractor.apply(entry);
                        return enumValue != null ? enumValue.name() : "";
                },
                sharedByNoa
        );
    }

    public  static SpreadsheetColumn ofDateTime(String header, Function<Entry, LocalDateTime> extractor, boolean sharedByNoa) {
        return new SpreadsheetColumn(
                header,
                entry -> {
                        LocalDateTime dateTime = extractor.apply(entry);
                        return dateTime == null ? "" : DateUtils.formatDate(dateTime, "yyyy-MM-dd HH:mm");
                },
                sharedByNoa
        );
    }

    public static SpreadsheetColumn ofBigDecimal(String header, Function<Entry, BigDecimal> extractor, boolean sharedByNoa) {
        return new SpreadsheetColumn(
                header,
                entry -> {
                        BigDecimal bigDecimal = extractor.apply(entry);
                        return bigDecimal != null ? bigDecimal.doubleValue() : null;
                },
                sharedByNoa
        );
    }

    public static SpreadsheetColumn ofInteger(String header, Function<Entry, Integer> extractor, boolean sharedByNoa) {
        return new SpreadsheetColumn(
                header,
                entry -> {
                        Integer intValue = extractor.apply(entry);
                        return intValue != null ? intValue.doubleValue() : null;
                },
                sharedByNoa
        );
    }
}
