package io.github.wolfraam.chessgame.pgn;

import io.github.wolfraam.chessgame.ChessGame;
import io.github.wolfraam.chessgame.move.IllegalMoveException;
import io.github.wolfraam.chessgame.notation.NotationType;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Imports games in PGN format.
 */
public class PGNImporter {
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final String NEW_LINE = "\n";
    private static final List<String> GAME_TERMINATIONS = List.of("1/2-1/2", "1-0", "0-1", "*");
    private Predicate<Map<PGNTag, String>> acceptTagsPredicate = pgnTagStringMap -> true;
    private ChessGame chessGame;
    private Function<String, ChessGame> fen2NewChessGameFunction = ChessGame::new;
    private File file;
    private boolean inMoveLines;
    private boolean lineInBraceComment;
    private int lineVariationDepth;
    private final List<String> lines = new ArrayList<>();
    private BiConsumer<String, RuntimeException> onError = (message, exception) -> { };
    private Consumer<ChessGame> onGame = game -> { };
    private Consumer<String> onWarning = message -> { };
    private final Map<PGNTag, String> pgnTag2Value = new EnumMap<>(PGNTag.class);

    /**
     * Imports the game from the InputStream. The InputStream is not closed.
     *
     * @throws UncheckedIOException when the InputStream can not be read
     */
    public void run(final InputStream inputStream) {
        file = null;
        runWithInputStream(inputStream);
    }

    /**
     * Imports the game from the File, and closes it afterwards.
     *
     * @throws FileNotFoundException when the file can not be opened
     * @throws UncheckedIOException  when the file can not be read
     */
    @SuppressWarnings("PMD.AvoidFileStream") // keeps the FileNotFoundException of the method signature
    public void run(final File file) throws FileNotFoundException {
        this.file = file;
        try (InputStream inputStream = new FileInputStream(file)) {
            runWithInputStream(inputStream);
        } catch (final FileNotFoundException e) {
            throw e;
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Sets a Predicate which determines whether the game should be imported, based on the supplied tags.
     */
    public void setAcceptTagsPredicate(final Predicate<Map<PGNTag, String>> acceptTagsPredicate) {
        this.acceptTagsPredicate = acceptTagsPredicate;
    }

    /**
     * Sets a Function which generates a ChessGame with the given FEN String. Use this when you want to use
     * a subclass of ChessGame.
     */
    public void setFen2NewChessGameFunction(final Function<String, ChessGame> fen2NewChessGameFunction) {
        this.fen2NewChessGameFunction = fen2NewChessGameFunction;
    }

    /**
     * Sets a Consumer which will be called with import errors. By default errors are ignored.
     */
    public void setOnError(final BiConsumer<String, RuntimeException> onError) {
        this.onError = onError;
    }

    /**
     * Sets a Consumer which will be called with the imported ChessGames.
     */
    public void setOnGame(final Consumer<ChessGame> onGame) {
        this.onGame = onGame;
    }

    /**
     * Sets a Consumer which will be called with import warnings. By default warnings are ignored.
     */
    public void setOnWarning(final Consumer<String> onWarning) {
        this.onWarning = onWarning;
    }

    private String getContext(final int lineNumber) {
        return (file == null ? "" : "File: " + file.getName() + " ") + "Line:" + lineNumber + " ";
    }

    private static String getGameTermination(final String line) {
        for (final String gameTermination : GAME_TERMINATIONS) {
            if (line.endsWith(gameTermination)) {
                return gameTermination;
            }
        }
        return null;
    }

    /**
     * @return whether the line ends the game: it ends with a game termination marker outside a comment or a
     * variation, which may go on over several lines. A rest of line comment (";") may follow the marker.
     */
    private boolean isLastLine(final String line) {
        int end = line.length();
        for (int i = 0; i < line.length(); i++) {
            final char c = line.charAt(i);
            if (lineInBraceComment) {
                lineInBraceComment = c != '}';
            } else if (c == ';') {
                end = i;
                break;
            } else if (c == '{') {
                lineInBraceComment = true;
            } else if (c == '(') {
                lineVariationDepth++;
            } else if (c == ')') {
                lineVariationDepth--;
            }
        }
        return !lineInBraceComment && lineVariationDepth <= 0
                && getGameTermination(line.substring(0, end).trim()) != null;
    }

    /**
     * Plays the move text of a game, its lines separated by new lines: a rest of line comment (";") ends at the end
     * of its line.
     */
    private void playMoves(final String moveText) {
        final String line = getLineForMessage(moveText);
        final StringBuilder stringBuilderComment = new StringBuilder();
        // the text of a {} comment is taken as it is, parentheses in it do not start or end a variation
        boolean inBraceComment = false;
        boolean inRestOfLineComment = false;
        // where the text of the rest of line comment starts in stringBuilderComment
        int restOfLineStart = 0;
        int variationDepth = 0;
        boolean isBeforeMove = true;
        boolean isTerminated = false;
        final StringTokenizer stringTokenizer = new StringTokenizer(moveText, " \t\n(){};", true);
        while (stringTokenizer.hasMoreTokens()) {
            final String token = stringTokenizer.nextToken();
            if (inRestOfLineComment) {
                if (NEW_LINE.equals(token)) {
                    inRestOfLineComment = false;
                    endRestOfLineComment(stringBuilderComment, restOfLineStart, variationDepth, isBeforeMove);
                } else {
                    stringBuilderComment.append(token);
                }
                continue;
            }
            if (inBraceComment) {
                if ("}".equals(token)) {
                    inBraceComment = false;
                    if (variationDepth == 0) {
                        addComment(new PGNComment(stringBuilderComment.toString()), isBeforeMove);
                        stringBuilderComment.setLength(0);
                        continue;
                    }
                }
                // the lines of a comment are joined with a space
                stringBuilderComment.append(NEW_LINE.equals(token) ? " " : token);
                continue;
            }
            switch (token) {
                case " ", "\t", NEW_LINE -> {
                    if (variationDepth != 0) {
                        stringBuilderComment.append(NEW_LINE.equals(token) ? " " : token);
                    }
                }
                case ";" -> {
                    inRestOfLineComment = true;
                    restOfLineStart = stringBuilderComment.length();
                }
                case "{" -> {
                    inBraceComment = true;
                    if (variationDepth != 0) {
                        stringBuilderComment.append(token);
                    }
                }
                case "(" -> {
                    if (variationDepth != 0) {
                        stringBuilderComment.append(token);
                    }
                    variationDepth++;
                }
                case ")" -> {
                    variationDepth--;
                    if (variationDepth < 0) {
                        throw new IllegalPGNException("Unexpected ) in line: " + line);
                    }
                    if (variationDepth == 0) {
                        addComment(new PGNVariation(stringBuilderComment.toString()), isBeforeMove);
                        stringBuilderComment.setLength(0);
                    } else {
                        stringBuilderComment.append(token);
                    }
                }
                case "}" -> throw new IllegalPGNException("Unexpected } in line: " + line);
                default -> {
                    if (variationDepth != 0) {
                        stringBuilderComment.append(token);
                    } else if (GAME_TERMINATIONS.contains(token)) {
                        isTerminated = true;
                    } else if (isTerminated) {
                        throw new IllegalPGNException("Move " + token + " after the game termination in line: " + line);
                    } else {
                        isBeforeMove = playToken(token, isBeforeMove, line);
                    }
                }
            }
        }
        if (inRestOfLineComment) {
            endRestOfLineComment(stringBuilderComment, restOfLineStart, variationDepth, isBeforeMove);
        }
        if (inBraceComment || variationDepth != 0) {
            throw new IllegalPGNException("Unterminated comment or variation in line: " + line);
        }
    }

    /**
     * @return the move text for an error message: on one line, without the game termination marker at its end
     */
    private static String getLineForMessage(final String moveText) {
        final String gameTermination = getGameTermination(moveText);
        final String line = gameTermination == null
                ? moveText
                : moveText.substring(0, moveText.length() - gameTermination.length());
        return line.replace('\n', ' ');
    }

    /**
     * Ends a rest of line comment. Outside a variation it becomes a comment of its own. In a variation it is written
     * into the text of the variation: as a {} comment, or, when its text has a "}", as a rest of line comment that
     * ends with a new line.
     */
    private void endRestOfLineComment(final StringBuilder stringBuilderComment, final int start,
                                      final int variationDepth, final boolean isBeforeMove) {
        final String text = stringBuilderComment.substring(start).trim();
        stringBuilderComment.setLength(start);
        if (variationDepth == 0) {
            addComment(new PGNComment(text), isBeforeMove);
            return;
        }
        if (text.indexOf('}') < 0) {
            // the end of the line separates the comment from what follows
            stringBuilderComment.append('{').append(text).append("} ");
        } else {
            stringBuilderComment.append(';').append(text).append('\n');
        }
    }

    private void addComment(final PGNComment pgnComment, final boolean isBeforeMove) {
        if (pgnComment.getText().isEmpty()) {
            return;
        }
        if (isBeforeMove) {
            chessGame.getPGNData().addPGNCommentBefore(chessGame.getMoves().size(), pgnComment);
        } else {
            chessGame.getPGNData().addPGNCommentAfter(chessGame.getMoves().size() - 1, pgnComment);
        }
    }

    /**
     * Plays a token of the move text outside comments and variations: a move number, a move, or both ("1.e4").
     * Numeric annotation glyphs ("$1") and the annotations after a move ("e4!", "Nf3?!") are skipped.
     *
     * @return whether the next comment comes before a move: after a move number, or after nothing
     */
    private boolean playToken(final String token, final boolean isBeforeMove, final String line) {
        if (token.startsWith("$")) {
            return isBeforeMove;
        }
        String move = token;
        boolean beforeMove = isBeforeMove;
        final int dot = token.indexOf('.');
        if (dot != -1) {
            final String beforeDot = token.substring(0, dot);
            if (!String.valueOf(chessGame.getFullMoveCount()).equals(beforeDot)) {
                throw new IllegalPGNException("Invalid move number " + beforeDot + " in line: " + line);
            }
            beforeMove = true;
            move = token.substring(token.lastIndexOf('.') + 1);
        }
        move = stripAnnotation(move);
        if (move.isEmpty()) {
            return beforeMove;
        }
        chessGame.playMove(NotationType.SAN, move);
        return false;
    }

    private static String stripAnnotation(final String move) {
        int end = move.length();
        while (end > 0 && (move.charAt(end - 1) == '!' || move.charAt(end - 1) == '?')) {
            end--;
        }
        return move.substring(0, end);
    }

    private void reset() {
        chessGame = null;
        inMoveLines = false;
        lineInBraceComment = false;
        lineVariationDepth = 0;
        pgnTag2Value.clear();
        lines.clear();
    }

    @SuppressWarnings("PMD.AvoidCatchingGenericException") // any exception in a game is reported, then the next game is read
    private void runWithInputStream(final InputStream inputStream) {
        reset();
        try {
            final BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            int lineNumber = 1;
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                if (lineNumber == 1 && line.startsWith(BYTE_ORDER_MARK)) {
                    line = line.substring(1);
                }
                line = line.trim();
                if (!line.isEmpty()) {
                    // a line of a comment over several lines may start with a command: "[%clk 0:03:00]"
                    if (line.startsWith("[") && !(lineInBraceComment && line.startsWith("[%"))) {
                        if (inMoveLines) {
                            onError.accept(getContext(lineNumber) + "Error: Previous Game did not end properly", null);
                            reset();
                        }
                        final PGNTagAndValue pgnTagAndValue = PGNTagAndValue.fromLine(line);
                        if (pgnTagAndValue != null) {
                            pgnTag2Value.put(pgnTagAndValue.pgnTag, pgnTagAndValue.value);
                        } else {
                            onWarning.accept(getContext(lineNumber) + "Unknown Tag, line: " + line);
                        }
                    } else {
                        inMoveLines = true;
                        if (pgnTag2Value.isEmpty()) {
                            onError.accept(getContext(lineNumber) + "Expected PGN Tags", null);
                            reset();
                        } else {
                            lines.add(line);
                            if (isLastLine(line)) {
                                String fen = pgnTag2Value.get(PGNTag.FEN);
                                if (fen == null) {
                                    fen = ChessGame.STANDARD_INITIAL_FEN;
                                }
                                if (acceptTagsPredicate.test(Collections.unmodifiableMap(pgnTag2Value))) {
                                    try {
                                        // an invalid FEN tag throws an IllegalArgumentException
                                        chessGame = fen2NewChessGameFunction.apply(fen);
                                        for (final Map.Entry<PGNTag, String> entry : pgnTag2Value.entrySet()) {
                                            chessGame.getPGNData().setPGNTag(entry.getKey(), entry.getValue());
                                        }
                                        playMoves(String.join(NEW_LINE, lines));
                                        onGame.accept(chessGame);
                                    } catch (final IllegalPGNException | IllegalMoveException | IllegalArgumentException e) {
                                        onError.accept(getContext(lineNumber) + e.getMessage(), null);
                                    } catch (final RuntimeException e) {
                                        onError.accept(getContext(lineNumber) + "Exception", e);
                                    }
                                }
                                reset();
                            }
                        }
                    }
                }
                lineNumber++;
            }
            if (inMoveLines) {
                onError.accept(getContext(lineNumber - 1) + "Error: Last Game did not end properly", null);
                reset();
            }
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
