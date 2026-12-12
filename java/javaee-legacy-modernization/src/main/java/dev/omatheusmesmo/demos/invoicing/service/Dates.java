package dev.omatheusmesmo.demos.invoicing.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

public final class Dates {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private Dates() {
    }

    public static LocalDate parse(String value) {
        try {
            return LocalDate.parse(value, FORMATTER);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("issueDate must be yyyy-MM-dd, got " + value);
        }
    }

    public static String format(LocalDate date) {
        return date.format(FORMATTER);
    }
}
