package io.github.wolfraam.chessgame.pgn;

import java.io.Serializable;
import java.time.Duration;

/**
 * The time control of a game with a single period: the time each side starts with and the increment per move,
 * written in the PGN tag "TimeControl" as "180+2" (seconds), or "300" without increment.
 *
 * @param initialTime the time each side starts with
 * @param increment   the time added after each move, zero when there is none
 */
public record TimeControl(Duration initialTime, Duration increment) implements Serializable {

    public TimeControl {
        if (initialTime == null || initialTime.isNegative()) {
            throw new IllegalArgumentException("Invalid initial time: " + initialTime);
        }
        if (increment == null || increment.isNegative()) {
            throw new IllegalArgumentException("Invalid increment: " + increment);
        }
    }

    public static TimeControl ofSeconds(final long initialSeconds, final long incrementSeconds) {
        return new TimeControl(Duration.ofSeconds(initialSeconds), Duration.ofSeconds(incrementSeconds));
    }

    /**
     * Parses the value of the PGN tag "TimeControl": "180+2" or "300", in seconds.
     *
     * @return the time control, or null for anything else: null, "?" (unknown), "-" (none), more than one period
     * ("40/7200:3600") or a sandclock ("*60")
     */
    public static TimeControl parse(final String text) {
        if (text == null) {
            return null;
        }
        final String trimmed = text.trim();
        final int plus = trimmed.indexOf('+');
        final String initial = plus < 0 ? trimmed : trimmed.substring(0, plus);
        final String increment = plus < 0 ? "0" : trimmed.substring(plus + 1);
        if (!isNumber(initial) || !isNumber(increment)) {
            return null;
        }
        return ofSeconds(Long.parseLong(initial), Long.parseLong(increment));
    }

    private static boolean isNumber(final String text) {
        return !text.isEmpty() && text.length() < 10 && text.chars().allMatch(c -> c >= '0' && c <= '9');
    }

    /**
     * @return the time control as the PGN tag "TimeControl" writes it: "180+2", or "300" without increment
     */
    @Override
    public String toString() {
        final long incrementSeconds = increment.getSeconds();
        return initialTime.getSeconds() + (incrementSeconds == 0 ? "" : "+" + incrementSeconds);
    }
}
