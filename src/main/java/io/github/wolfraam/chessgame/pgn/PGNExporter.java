package io.github.wolfraam.chessgame.pgn;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.board.Side;
import io.github.wolfraam.chessgame.notation.NotationType;
import io.github.wolfraam.chessgame.result.ChessGameResultType;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Exports games in PGN format, following the export format of the PGN standard:
 * <ul>
 *     <li>the Seven Tag Roster comes first, in its order, with "?" (or "????.??.??", "*") for what is unknown;</li>
 *     <li>a game that does not start from the standard position gets the tags "SetUp" and "FEN";</li>
 *     <li>then the other tags that have a value;</li>
 *     <li>move numbers count from the initial position, and a move of black only gets one when it is the first move
 *     or follows a comment.</li>
 * </ul>
 */
public class PGNExporter {
    private static final Map<PGNTag, String> SEVEN_TAG_ROSTER = new LinkedHashMap<>();
    private static final Set<PGNTag> TAGS_WRITTEN_FIRST = EnumSet.of(PGNTag.SET_UP, PGNTag.FEN);

    static {
        SEVEN_TAG_ROSTER.put(PGNTag.EVENT, "?");
        SEVEN_TAG_ROSTER.put(PGNTag.SITE, "?");
        SEVEN_TAG_ROSTER.put(PGNTag.DATE, PGNDate.UNKNOWN.toString());
        SEVEN_TAG_ROSTER.put(PGNTag.ROUND, "?");
        SEVEN_TAG_ROSTER.put(PGNTag.WHITE, "?");
        SEVEN_TAG_ROSTER.put(PGNTag.BLACK, "?");
        SEVEN_TAG_ROSTER.put(PGNTag.RESULT, ChessGameResultType.PGN_UNKNOWN);
        TAGS_WRITTEN_FIRST.addAll(SEVEN_TAG_ROSTER.keySet());
    }

    private boolean firstGame = true;
    private final PrintWriter printWriter;

    public PGNExporter(final OutputStream outputStream) {
        printWriter = new PrintWriter(outputStream, false, StandardCharsets.UTF_8);
    }

    public void write(final ChessGame chessGame) {
        if (firstGame) {
            firstGame = false;
        } else {
            printWriter.println();
        }
        final PGNData pgnData = chessGame.getPGNData();
        for (final Map.Entry<PGNTag, String> entry : SEVEN_TAG_ROSTER.entrySet()) {
            final String value = pgnData.getPGNTagValue(entry.getKey());
            writeTag(entry.getKey(), value == null ? entry.getValue() : value);
        }
        if (!ChessGame.STANDARD_INITIAL_FEN.equals(chessGame.getInitialFen())) {
            writeTag(PGNTag.SET_UP, "1");
            writeTag(PGNTag.FEN, chessGame.getInitialFen());
        }
        for (final PGNTag pgnTag : chessGame.getAvailablePGNTags()) {
            if (!TAGS_WRITTEN_FIRST.contains(pgnTag)) {
                writeTag(pgnTag, pgnData.getPGNTagValue(pgnTag));
            }
        }
        printWriter.println();
        StringBuilder currentLine = new StringBuilder();
        for (final Token token : getTokens(chessGame)) {
            final boolean needsLeadingSpace = !currentLine.isEmpty();
            if (78 < currentLine.length() + token.text().length() + (needsLeadingSpace ? 1 : 0)) {
                printWriter.println(currentLine);
                currentLine = new StringBuilder();
            }
            if (!currentLine.isEmpty()) {
                currentLine.append(' ');
            }
            currentLine.append(token.text());
            if (token.endsLine()) {
                printWriter.println(currentLine);
                currentLine = new StringBuilder();
            }
        }
        if (!currentLine.isEmpty()) {
            printWriter.println(currentLine);
        }

        printWriter.flush();
    }

    /**
     * Adds the words of the comment, so the comment can be spread over several lines. A comment with a "}" can not
     * be a {} comment: it becomes a rest of line comment (";"), which ends its line. The rest of line comments in a
     * variation end their line as well.
     */
    private void addComment(final PGNComment pgnComment, final List<Token> list) {
        final String text = pgnComment.getText();
        if (!(pgnComment instanceof PGNVariation) && text.indexOf('}') >= 0) {
            list.add(new Token(";" + text.replace('\r', ' ').replace('\n', ' '), true));
            return;
        }
        final String s = pgnComment instanceof PGNVariation ? "(" + text + ")" : "{" + text + "}";
        final String[] lines = s.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            final String[] words = lines[i].split(" ");
            for (int j = 0; j < words.length; j++) {
                // a line after a rest of line comment does not start with a space
                if (i == 0 || j > 0 || !words[j].isEmpty()) {
                    list.add(new Token(words[j], j == words.length - 1 && i < lines.length - 1));
                }
            }
        }
    }

    private String escape(final String unescaped) {
        if (!unescaped.contains("\"") && !unescaped.contains("\\")) {
            return unescaped;
        }
        final StringBuilder stringBuilder = new StringBuilder();
        for (final char c : unescaped.toCharArray()) {
            if (c == '\\') {
                stringBuilder.append("\\\\");
            } else if (c == '"') {
                stringBuilder.append("\\\"");
            } else {
                stringBuilder.append(c);
            }
        }
        return stringBuilder.toString();
    }

    private List<Token> getTokens(final ChessGame chessGame) {
        final PGNData pgnData = chessGame.getPGNData();
        final List<Token> list = new ArrayList<>();
        int ply = 0;
        boolean followsComment = true;
        for (final String move : chessGame.getNotationList(NotationType.SAN)) {
            final List<PGNComment> commentsBefore = pgnData.getPGNCommentsBefore(ply);
            // a comment before a move of black is read back as a comment after the move of white,
            // unless the move number of black comes first
            if (chessGame.getSideToMove(ply) == Side.WHITE || followsComment || !commentsBefore.isEmpty()) {
                list.add(new Token(chessGame.getMoveNumberText(ply, true), false));
            }
            for (final PGNComment pgnComment : commentsBefore) {
                addComment(pgnComment, list);
            }
            list.add(new Token(move, false));
            final List<PGNComment> commentsAfter = pgnData.getPGNCommentsAfter(ply);
            for (final PGNComment pgnComment : commentsAfter) {
                addComment(pgnComment, list);
            }
            followsComment = !commentsAfter.isEmpty();
            ply++;
        }
        final String result = pgnData.getPGNTagValue(PGNTag.RESULT);
        list.add(new Token(result == null ? ChessGameResultType.PGN_UNKNOWN : result, false));
        return list;
    }

    /**
     * A word of the move text.
     *
     * @param text     the word
     * @param endsLine whether the line ends after the word, as it must after a rest of line comment
     */
    private record Token(String text, boolean endsLine) {
    }

    private void writeTag(final PGNTag pgnTag, final String value) {
        printWriter.print('[');
        printWriter.print(pgnTag.getTag());
        printWriter.print(" \"");
        printWriter.print(escape(value));
        printWriter.println("\"]");
    }
}
