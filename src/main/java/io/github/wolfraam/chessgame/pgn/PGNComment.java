package io.github.wolfraam.chessgame.pgn;

import java.io.Serial;
import java.io.Serializable;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A comment in the move text of a PGN game. A comment can hold commands, like "[%clk 0:03:00]" or "[%eval 0.17]",
 * as chess servers write them.
 */
public class PGNComment implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;


    private static final Pattern COMMAND_PATTERN = Pattern.compile("\\[%(\\w+)\\s+([^]]*?)\\s*]");

    /**
     * Formats a duration the way the commands "clk" and "emt" write it: "1:05:09", or "0:00:09.5" with a fraction
     * of a second.
     */
    public static String formatDuration(final Duration duration) {
        final long totalMillis = duration.toMillis();
        final long totalSeconds = totalMillis / 1000;
        final long millis = totalMillis % 1000;
        final StringBuilder stringBuilder = new StringBuilder(String.format(Locale.ROOT, "%d:%02d:%02d",
                totalSeconds / 3600, (totalSeconds / 60) % 60, totalSeconds % 60));
        if (millis != 0) {
            stringBuilder.append(String.format(Locale.ROOT, ".%03d", millis));
            while (stringBuilder.charAt(stringBuilder.length() - 1) == '0') {
                stringBuilder.setLength(stringBuilder.length() - 1);
            }
        }
        return stringBuilder.toString();
    }

    /**
     * Parses a duration the way the commands "clk" and "emt" write it: "h:mm:ss", where the seconds can have a
     * fraction ("0:02:59.9"). "mm:ss" is accepted as well.
     *
     * @return the duration, or null when the text can not be parsed
     */
    public static Duration parseDuration(final String text) {
        if (text == null) {
            return null;
        }
        final String[] parts = text.trim().split(":", -1);
        if (parts.length < 2 || parts.length > 3) {
            return null;
        }
        try {
            long minutes = 0;
            for (int i = 0; i < parts.length - 1; i++) {
                if (!isDigits(parts[i])) {
                    return null;
                }
                minutes = minutes * 60 + Long.parseLong(parts[i]);
            }
            final String lastPart = parts[parts.length - 1];
            if (lastPart.isEmpty() || !Character.isDigit(lastPart.charAt(0))) {
                return null;
            }
            final double lastSeconds = Double.parseDouble(lastPart);
            return Duration.ofMinutes(minutes).plusMillis(Math.round(lastSeconds * 1000));
        } catch (final NumberFormatException e) {
            return null;
        }
    }

    private static boolean isDigits(final String text) {
        return !text.isEmpty() && text.length() < 10 && text.chars().allMatch(Character::isDigit);
    }

    private final String text;

    public PGNComment(final String text) {
        this.text = text;
    }

    /**
     * @return the value of the command with the name, "0:03:00" for "[%clk 0:03:00]"; null when the comment does not
     * have it
     */
    public String getCommand(final String name) {
        return getCommands().get(name);
    }

    /**
     * @return the commands of the comment by their name, in the order in which they are written
     */
    public Map<String, String> getCommands() {
        final Map<String, String> commands = new LinkedHashMap<>();
        final Matcher matcher = COMMAND_PATTERN.matcher(text);
        while (matcher.find()) {
            commands.putIfAbsent(matcher.group(1), matcher.group(2));
        }
        return commands;
    }

    public String getText() {
        return text;
    }

    /**
     * @return the text of the comment without its commands
     */
    public String getTextWithoutCommands() {
        return COMMAND_PATTERN.matcher(text).replaceAll("").replaceAll("\\s+", " ").trim();
    }

    /**
     * @return a comment with the command set to the value: replaced where the comment already has it, or else
     * added at the start. A value of null removes the command.
     */
    public PGNComment withCommand(final String name, final String value) {
        final String replacement = value == null ? "" : "[%" + name + " " + value + "]";
        final Matcher matcher = COMMAND_PATTERN.matcher(text);
        while (matcher.find()) {
            if (matcher.group(1).equals(name)) {
                final String newText = text.substring(0, matcher.start()) + replacement + text.substring(matcher.end());
                return new PGNComment(newText.replaceAll("\\s+", " ").trim());
            }
        }
        if (value == null) {
            return this;
        }
        return new PGNComment(text.isBlank() ? replacement : replacement + " " + text.trim());
    }
}
