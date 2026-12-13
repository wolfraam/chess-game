package io.github.wolfraam.chessgame.pgn;

/**
 * A PGN tag with its value.
 */
public class PGNTagAndValue {

    public static PGNTagAndValue fromLine(final String line) {
        final PGNTag pgnTag = determinePGNTag(line);
        if (pgnTag == null) {
            return null;
        }

        String restOfLine = line.substring(pgnTag.getTag().length() + 1);
        restOfLine = restOfLine.substring(restOfLine.indexOf('"') + 1);
        if (restOfLine.endsWith("\"]")) {
            final String value = restOfLine.substring(0, restOfLine.lastIndexOf("\"]")).trim();
            return new PGNTagAndValue(pgnTag, unescape(value));
        } else {
            return null;
        }
    }

    /**
     * Undoes the escapes of a tag value in one pass, so an escaped backslash before a quote stays a backslash:
     * {@code \"} is a quote and {@code \\} a backslash.
     */
    private static String unescape(final String escaped) {
        if (escaped.indexOf('\\') < 0) {
            return escaped;
        }
        final StringBuilder stringBuilder = new StringBuilder(escaped.length());
        int i = 0;
        while (i < escaped.length()) {
            final char c = escaped.charAt(i);
            final boolean isEscape = c == '\\' && i + 1 < escaped.length()
                    && (escaped.charAt(i + 1) == '"' || escaped.charAt(i + 1) == '\\');
            if (isEscape) {
                stringBuilder.append(escaped.charAt(i + 1));
                i += 2;
            } else {
                stringBuilder.append(c);
                i++;
            }
        }
        return stringBuilder.toString();
    }

    private static PGNTag determinePGNTag(final String line) {
        for (final PGNTag pgnTag : PGNTag.values()) {
            if (line.startsWith("[" + pgnTag.getTag() + " ")) {
                return pgnTag;
            }
        }
        return null;
    }

    public final PGNTag pgnTag;

    public final String value;

    public PGNTagAndValue(final PGNTag pgnTag, final String value) {
        this.pgnTag = pgnTag;
        this.value = value;
    }
}
