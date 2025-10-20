package pl.inero.seatech.commons.utils;

import jakarta.annotation.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BigDecimalUtils {

    public static boolean nullableBigDecimalEquals(@Nullable BigDecimal a, @Nullable BigDecimal b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.compareTo(b) == 0;
    }

    public static String bigDecimalToCurrencyString(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return value.setScale(2, RoundingMode.UP).toString();
    }
}
