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
import java.util.EnumMap;
import java.util.LinkedList;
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
    private static final List<String> GAME_TERMINATIONS = List.of("1/2-1/2", "1-0", "0-1", "*");
    private Predicate<Map<PGNTag, String>> acceptTagsPredicate = pgnTagStringMap -> true;
    private ChessGame chessGame;
    private Function<String, ChessGame> fen2NewChessGameFunction = ChessGame::new;
    private File file;
    private boolean inMoveLines;
    private int indentLevel;
    private final List<String> lines = new LinkedList<>();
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

    private boolean isLastLine(final String line) {
        return getGameTermination(line) != null;
    }

    private void playMoves(final String moveText) {
        // the game termination marker is at the end, the same characters may occur earlier in a comment
        final String gameTermination = getGameTermination(moveText);
        final String line = gameTermination == null
                ? moveText
                : moveText.substring(0, moveText.length() - gameTermination.length());

        final StringBuilder stringBuilderComment = new StringBuilder();
        boolean isBeforeMove = true;
        final StringTokenizer stringTokenizer = new StringTokenizer(line, " \t(){}", true);
        while (stringTokenizer.hasMoreTokens()) {
            final String token = stringTokenizer.nextToken();
            switch (token) {
                case " ":
                case "\t":
                    if (indentLevel != 0) {
                        stringBuilderComment.append(token);
                    }
                    break;
                case "(":
                case "{":
                    if (indentLevel != 0) {
                        stringBuilderComment.append(token);
                    }
                    indentLevel++;
                    break;
                case ")":
                case "}":
                    indentLevel--;
                    if (indentLevel != 0) {
                        stringBuilderComment.append(token);
                    }
                    if (indentLevel == 0) {
                        if (!stringBuilderComment.isEmpty()) {
                            final PGNComment pgnComment;
                            if (")".equals(token)) {
                                pgnComment = new PGNVariation(stringBuilderComment.toString());
                            } else {
                                pgnComment = new PGNComment(stringBuilderComment.toString());
                            }
                            final int index = chessGame.getMoves().size() - (isBeforeMove ? 0 : 1);
                            if (isBeforeMove) {
                                chessGame.getPGNData().addPGNCommentBefore(index, pgnComment);
                            } else {
                                chessGame.getPGNData().addPGNCommentAfter(index, pgnComment);
                            }
                            stringBuilderComment.setLength(0);
                        }
                    }
                    break;
                default:
                    if (indentLevel == 0) {
                        if (token.indexOf('.') != -1) {
                            final String beforeDot = token.substring(0, token.indexOf('.'));
                            final String afterDot = token.substring(token.lastIndexOf('.') + 1);
                            final int processedNumber = Integer.parseInt(beforeDot);
                            if (processedNumber != chessGame.getFullMoveCount()) {
                                throw new IllegalPGNException("Invalid move number " + beforeDot + " in line: " + line);
                            }
                            isBeforeMove = true;
                            if (!afterDot.isEmpty()) {
                                chessGame.playMove(NotationType.SAN, afterDot);
                                isBeforeMove = false;
                            }
                        } else {
                            chessGame.playMove(NotationType.SAN, token);
                            isBeforeMove = false;
                        }
                    } else {
                        stringBuilderComment.append(token);
                    }
                    break;
            }
        }
    }

    private void reset() {
        chessGame = null;
        inMoveLines = false;
        indentLevel = 0;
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
                line = line.trim();
                if (!line.isEmpty()) {
                    if (line.startsWith("[")) {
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
                                if (acceptTagsPredicate.test(pgnTag2Value)) {
                                    chessGame = fen2NewChessGameFunction.apply(fen);
                                    for (final Map.Entry<PGNTag, String> entry : pgnTag2Value.entrySet()) {
                                        chessGame.getPGNData().setPGNTag(entry.getKey(), entry.getValue());
                                    }
                                    try {
                                        playMoves(String.join(" ", lines));
                                        onGame.accept(chessGame);
                                    } catch (final IllegalPGNException | IllegalMoveException e) {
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
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
