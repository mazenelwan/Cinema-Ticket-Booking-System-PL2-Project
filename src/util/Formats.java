package util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/** Parsing and formatting of dates and money. */
public final class Formats {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);

    private Formats() { }

    public static String dateTime(LocalDateTime value) {
        return value.format(DATE_TIME);
    }

    public static LocalDateTime parseDateTime(String text) {
        try {
            return LocalDateTime.parse(text.trim(), DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Use the date format yyyy-MM-dd HH:mm, e.g. 2026-12-25 18:30.");
        }
    }

    public static LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim(), DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Use the date format yyyy-MM-dd.");
        }
    }

    public static String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " EGP";
    }

    public static BigDecimal parseMoney(String text) {
        try {
            BigDecimal value = new BigDecimal(text.trim());
            Check.that(value.scale() <= 2, "Use at most two decimal places.");
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Price must be a number.");
        }
    }

    public static int parseInt(String text, String field) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a whole number.");
        }
    }
}
