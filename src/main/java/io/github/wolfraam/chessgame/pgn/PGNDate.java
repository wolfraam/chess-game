package io.github.wolfraam.chessgame.pgn;

import java.io.Serializable;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;

/**
 * A date as PGN writes it, "yyyy.mm.dd", of which each part can be unknown: "1972.??.??". An unknown part is null.
 *
 * @param year  the year, or null when unknown
 * @param month the month, 1 to 12, or null when unknown
 * @param day   the day of the month, 1 to 31, or null when unknown
 */
public record PGNDate(Integer year, Integer month, Integer day) implements Serializable {

    /**
     * The date of which nothing is known: "????.??.??".
     */
    public static final PGNDate UNKNOWN = new PGNDate(null, null, null);

    /**
     * @throws IllegalArgumentException when a known part is out of range, or the date does not exist
     */
    public PGNDate {
        if (month != null && (month < 1 || month > 12)) {
            throw new IllegalArgumentException("Invalid month: " + month);
        }
        if (day != null && (day < 1 || day > 31)) {
            throw new IllegalArgumentException("Invalid day: " + day);
        }
        if (year != null && month != null && day != null) {
            try {
                LocalDate.of(year, month, day);
            } catch (final DateTimeException e) {
                throw new IllegalArgumentException("Invalid date: " + year + "." + month + "." + day, e);
            }
        }
    }

    public static PGNDate of(final LocalDate localDate) {
        return new PGNDate(localDate.getYear(), localDate.getMonthValue(), localDate.getDayOfMonth());
    }

    /**
     * Parses a PGN date: "2024.08.23", with question marks for an unknown part ("2024.??.??"). Leading and trailing
     * spaces are ignored.
     *
     * @return the date, or null when the text is null or is not a PGN date
     */
    public static PGNDate parse(final String text) {
        if (text == null) {
            return null;
        }
        final String[] parts = text.trim().split("\\.", -1);
        if (parts.length != 3) {
            return null;
        }
        try {
            return new PGNDate(parsePart(parts[0]), parsePart(parts[1]), parsePart(parts[2]));
        } catch (final IllegalArgumentException e) {
            // also NumberFormatException
            return null;
        }
    }

    private static Integer parsePart(final String part) {
        if (!part.isEmpty() && part.chars().allMatch(c -> c == '?')) {
            return null;
        }
        if (!part.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException(part);
        }
        return Integer.parseInt(part);
    }

    /**
     * @return whether the year, the month and the day are all known
     */
    public boolean isComplete() {
        return year != null && month != null && day != null;
    }

    /**
     * @return the date, or null when a part of it is unknown
     */
    public LocalDate toLocalDate() {
        return isComplete() ? LocalDate.of(year, month, day) : null;
    }

    /**
     * @return the date, with the first month or day for one that is unknown, or null when the year is unknown
     */
    public LocalDate toLocalDateOrFirstDay() {
        if (year == null) {
            return null;
        }
        return LocalDate.of(year, month == null ? 1 : month, day == null ? 1 : day);
    }

    /**
     * @return the date as PGN writes it: "2024.08.23", "2024.??.??"
     */
    @Override
    public String toString() {
        return (year == null ? "????" : String.format(Locale.ROOT, "%04d", year))
                + "." + (month == null ? "??" : String.format(Locale.ROOT, "%02d", month))
                + "." + (day == null ? "??" : String.format(Locale.ROOT, "%02d", day));
    }
}
